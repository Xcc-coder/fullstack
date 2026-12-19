package com.minishop.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.minishop.dto.request.ProductCreateRequest;
import com.minishop.dto.response.ProductPageResult;
import com.minishop.dto.response.ProductView;
import com.minishop.dto.request.ProductUpdateRequest;
import com.minishop.entity.Category;
import com.minishop.entity.Product;
import com.minishop.exception.BadRequestException;
import com.minishop.exception.CategoryNotFoundException;
import com.minishop.exception.ProductNotFoundException;
import com.minishop.mapper.CategoryMapper;
import com.minishop.mapper.ProductMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 商品业务层。
 * <p>
 * 当前有五件事：分页查出未删除商品列表、按 id 查一条、新增、修改、按 id 删除。
 * 删除时内部仍把 deleted 改成 1，列表和详情只查未删除行。页面文案只写「删除」。
 * 分类列表仍是全量；只有商品列表分页。
 * 商品列表先查 Redis，未命中再查库并写入 5 分钟缓存。
 * 新增、修改、删除成功后清掉全部商品列表缓存 key。
 * 列表支持按商品名关键字模糊搜索。返回给前端的是 ProductView，里面带 categoryName。
 * Controller 不直接操作 Mapper，分类是否可用也在这里判断。
 */
@Service
public class ProductService {

    /**
     * 搜索关键字最长长度。商品名表字段最长 100，搜索框按 50 限制，避免无意义的超长 LIKE。
     */
    private static final int KEYWORD_MAX_LENGTH = 50;

    /**
     * 商品 Mapper，负责往 product 表插入和回查。
     */
    @Resource
    private ProductMapper productMapper;

    /**
     * 分类 Mapper。新增商品前要确认 categoryId 对应未删除分类。
     * 组装 ProductView 时，也用它把 categoryId 换成分类名。
     */
    @Resource
    private CategoryMapper categoryMapper;

    /**
     * 商品列表缓存。命中则不再查 product 表；写操作成功后按前缀清理。
     */
    @Resource
    private ProductListCacheService productListCacheService;

    /**
     * 分页查询未删除商品列表。
     * <p>
     * 只返回 deleted = 0 的行。
     * categoryId 有值时，只返回该分类下的商品。
     * status 有值时，只返回该上架状态的商品：1 上架，0 下架。
     * keyword 有值时，按商品名模糊匹配，例如搜「鼠标」能命中「无线鼠标」。
     * 这些筛选都传时，条件同时生效。
     * <p>
     * 分页约定：
     * <ul>
     *   <li>page：页码，从 1 开始。Controller 默认 1。</li>
     *   <li>size：每页条数。Controller 默认 10，最大 50。</li>
     *   <li>total：符合筛选条件的总条数，由分页插件另查一次 COUNT。</li>
     *   <li>records：当前页商品，每一项都带 categoryName。没有数据时是空列表。</li>
     *   <li>fromCache：true 来自 Redis，false 来自本次数据库查询。</li>
     * </ul>
     * MyBatis Plus 的 Page 页码也是从 1 开始，和接口约定一致。
     * <p>
     * 缓存：先按 page、size、categoryId、status、keyword 拼 key。命中直接返回。未命中查库，再写入 Redis，TTL 5 分钟。
     * Redis 不可用时 get 返回 null，这里照常查库，fromCache 为 false。
     *
     * @param categoryId 可选。按分类筛选；不传则不按分类过滤
     * @param status     可选。按上下架筛选；不传则不按状态过滤
     * @param keyword    可选。按商品名搜索；空白等于没搜索
     * @param page       页码，从 1 开始
     * @param size       每页条数
     * @return 分页结果，含 records / total / page / size / fromCache
     */
    public ProductPageResult listActive(Long categoryId, Integer status, String keyword, long page, long size) {
        // 先把关键字整理成「空白=没搜索」。缓存 key 和 SQL 条件必须用同一份整理结果。
        String normalizedKeyword = normalizeKeyword(keyword);

        // 同一组 page / size / categoryId / status / keyword 共用一把 key。
        String cacheKey = productListCacheService.buildKey(categoryId, status, normalizedKeyword, page, size);
        ProductPageResult cached = productListCacheService.get(cacheKey);
        if (cached != null) {
            // 命中：不再访问 MySQL。页面会看到 fromCache=true。
            return cached;
        }

        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        // 明确只查正常商品。实体上有 @TableLogic，这里再写一次，读代码时能直接看到过滤条件。
        wrapper.eq(Product::getDeleted, 0);
        // categoryId 没传就不加这个条件，避免把「没筛选」误写成 category_id IS NULL。
        wrapper.eq(categoryId != null, Product::getCategoryId, categoryId);
        // status 没传就不加这个条件。传了才区分上架 / 下架。
        wrapper.eq(status != null, Product::getStatus, status);
        if (normalizedKeyword != null) {
            // like 会生成 name LIKE '%关键字%'。
            // 先把用户输入里的 %、_、\ 转义掉，否则搜「100%」会把 % 当成通配符，结果比预期多。
            wrapper.like(Product::getName, escapeLike(normalizedKeyword));
        }
        wrapper.orderByAsc(Product::getId);

        // Page 的第一个参数是页码，第二个参数是每页条数。
        // selectPage 会走分页插件：先查当前页 records，再查 total。
        Page<Product> mpPage = new Page<>(page, size);
        productMapper.selectPage(mpPage, wrapper);

        ProductPageResult result = new ProductPageResult();
        // records：当前页数据。插件查不到时给空列表，避免前端读到 null。
        // 这里立刻转成 ProductView，页面不用再拿 categoryId 去对分类表。
        result.setRecords(toViews(mpPage.getRecords()));
        // total：符合条件的总条数，不是当前页条数。
        result.setTotal(mpPage.getTotal());
        // page / size 把本次实际使用的页码和每页条数回给前端。
        result.setPage(mpPage.getCurrent());
        result.setSize(mpPage.getSize());
        // 本次是数据库查询。写入缓存时也会把 fromCache 存成 false。
        result.setFromCache(false);
        productListCacheService.put(cacheKey, result);
        return result;
    }

    /**
     * 按 id 查询一条未删除商品，并带上分类名。
     * <p>
     * 只返回 deleted = 0 的行。id 不存在，或已经删除时，抛出 ProductNotFoundException，
     * 由 ApiExceptionAdvice 转成 HTTP 404。不要返回 null，否则调用方会以为查成功了。
     * 404 文案用「商品不存在或已删除」，给用户看时不写实现细节。
     *
     * @param id 查询参数里的商品 id
     * @return 商品展示对象，含 categoryName、价格、库存、状态、时间
     */
    public ProductView getActiveById(Long id) {
        return toView(requireActiveProduct(id));
    }

    /**
     * 新增一条商品，并返回写入后的展示对象。
     * <p>
     * 分类校验失败时抛 CategoryNotFoundException，由现有 ApiExceptionAdvice 转成 HTTP 404。
     * 为什么用 404 而不是 400：请求体字段本身合法，但指向的分类不存在或已软删，语义是「找不到可用分类」，
     * 和分类详情、修改、删除找不到时保持一致，调用方可以用同一套 404 处理。
     *
     * @param request 已经通过字段校验的请求体
     * @return 新建后的商品，包含数据库生成的 id、时间和分类名
     */
    public ProductView create(ProductCreateRequest request) {
        // 分类校验抽到 requireActiveCategory，修改时走同一套规则。
        requireActiveCategory(request.getCategoryId());

        // trim 商品名，避免库里留下首尾空格。
        String name = request.getName().trim();

        Product product = new Product();
        product.setCategoryId(request.getCategoryId());
        product.setName(name);
        product.setPrice(request.getPrice());
        // 库存不传时按 0。表上也有 DEFAULT 0，这里显式写上，回查前对象里也有值。
        product.setStock(request.getStock() == null ? 0 : request.getStock());
        // 状态不传时按 1 上架。题目允许 status 默认 1。
        product.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        // 新商品默认未删除。
        product.setDeleted(0);

        // insert 之后，自增主键会填回 product.id。
        productMapper.insert(product);

        // 列表内容已经变了。清掉全部商品列表缓存，下次 GET list 会重新查库。
        productListCacheService.evictAll();

        // 再查一次，把数据库生成的 createdAt / updatedAt 读回来，并补上分类名。
        return toView(productMapper.selectById(product.getId()));
    }

    /**
     * 修改一条未删除商品，并返回更新后的展示对象。
     * <p>
     * 商品 id 不存在或已软删：抛 ProductNotFoundException，HTTP 404。
     * 分类不存在或已软删：抛 CategoryNotFoundException，HTTP 404。
     * 不能在更新 0 行之后还返回成功。
     *
     * @param request 已经通过字段校验的请求体
     * @return 更新后的商品，含最新分类名
     */
    public ProductView update(ProductUpdateRequest request) {
        // Product 实体有 @TableLogic，selectById 只会查到 deleted = 0 的行。
        requireActiveProduct(request.getId());

        // 分类校验和新增相同：必须是未删除分类。
        requireActiveCategory(request.getCategoryId());

        String name = request.getName().trim();

        // 只准备要改的字段。null 字段默认不写进 UPDATE，所以这里把业务字段都 set 上。
        Product toUpdate = new Product();
        toUpdate.setId(request.getId());
        toUpdate.setCategoryId(request.getCategoryId());
        toUpdate.setName(name);
        toUpdate.setPrice(request.getPrice());
        toUpdate.setStock(request.getStock());
        toUpdate.setStatus(request.getStatus());

        // updateById 会带上 deleted = 0。影响行数为 0 时按找不到处理。
        int rows = productMapper.updateById(toUpdate);
        if (rows == 0) {
            throw new ProductNotFoundException(request.getId());
        }

        // 名称、价格、库存、分类、上下架都可能变。整组列表缓存都要清。
        productListCacheService.evictAll();

        // 再查一次，把 ON UPDATE 刷新后的 updatedAt 读回来，并补上分类名。
        return toView(productMapper.selectById(request.getId()));
    }

    /**
     * 按 id 删除一条未删除商品。
     * <p>
     * 内部不执行 DELETE FROM，只把 deleted 从 0 改成 1。
     * 列表接口只查 deleted = 0，所以删完后这条不会再出现。
     * 找不到、或已经 deleted = 1 时，抛出 ProductNotFoundException，最终 HTTP 404。
     * 404 文案用「商品不存在或已删除」，给用户看时不写实现细节。
     *
     * @param id 要删除的商品 id
     * @return 被删除的商品 id
     */
    public Long delete(Long id) {
        requireActiveProduct(id);

        // deleteById 在有 @TableLogic 时，会改写成 UPDATE product SET deleted = 1 WHERE id = ? AND deleted = 0。
        int rows = productMapper.deleteById(id);
        if (rows == 0) {
            throw new ProductNotFoundException(id);
        }

        // 删除成功后列表少了一条。清缓存，避免 5 分钟内还返回旧分页。
        productListCacheService.evictAll();

        // 成功时把 id 交回给 Controller。删除后列表里已经看不到这条。
        return id;
    }

    /**
     * 确认商品存在且未删除。查询、修改、删除共用，避免三处写出不一样的 404 规则。
     *
     * @param id 商品 id
     * @return 未删除商品实体
     */
    private Product requireActiveProduct(Long id) {
        // selectById 会生成 SELECT ... WHERE id = ? AND deleted = 0
        // 因为实体上有 @TableLogic，已删除的行查出来是 null，和「id 不存在」走同一条失败路径。
        Product product = productMapper.selectById(id);
        if (product == null) {
            throw new ProductNotFoundException(id);
        }
        // 再写一次 deleted 判断，是为了读代码时明确：这个接口绝不返回已删商品。
        if (product.getDeleted() != null && product.getDeleted() != 0) {
            throw new ProductNotFoundException(id);
        }
        return product;
    }

    /**
     * 确认分类存在且未删除。新增和修改共用这一段，避免两处写出不一样的规则。
     *
     * @param categoryId 请求里的分类 id
     */
    private void requireActiveCategory(Long categoryId) {
        Category category = categoryMapper.selectById(categoryId);
        if (category == null) {
            throw new CategoryNotFoundException(categoryId);
        }
        if (category.getDeleted() != null && category.getDeleted() != 0) {
            throw new CategoryNotFoundException(categoryId);
        }
    }

    /**
     * 把搜索关键字整理成查询条件。
     * null、空串、只有空格都当成没搜索。
     * 去掉首尾空格后如果超过 50 个字符，按业务拒绝，最终 HTTP 400。
     *
     * @param keyword 请求里的原始关键字
     * @return 可用于 SQL 和缓存 key 的关键字；没搜索时返回 null
     */
    private String normalizeKeyword(String keyword) {
        if (keyword == null) {
            return null;
        }
        String trimmed = keyword.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.length() > KEYWORD_MAX_LENGTH) {
            throw new BadRequestException("搜索关键字最多 50 个字符");
        }
        return trimmed;
    }

    /**
     * 转义 LIKE 通配符。
     * MySQL 默认把 % 当成任意多个字符，把 _ 当成任意一个字符。
     * 用户搜的是商品名里的字面字符，不是通配符，所以先把 \、%、_ 前面加上反斜杠。
     *
     * @param keyword 已经 trim 过的关键字
     * @return 可以安全放进 LIKE 的字符串
     */
    private String escapeLike(String keyword) {
        return keyword
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    /**
     * 把当前页商品实体转成带分类名的展示对象。
     * 先收集本页用到的分类 id，再一次性查出分类名，避免每一条商品都查一次分类表。
     *
     * @param products 当前页商品。允许为 null 或空
     * @return 展示对象列表；没有数据时返回空列表，不是 null
     */
    private List<ProductView> toViews(List<Product> products) {
        if (products == null || products.isEmpty()) {
            return List.of();
        }

        // 本页可能有多条商品属于同一个分类。用 Set 去重后再查，减少重复 id。
        Set<Long> categoryIds = new HashSet<>();
        for (Product product : products) {
            if (product.getCategoryId() != null) {
                categoryIds.add(product.getCategoryId());
            }
        }

        Map<Long, String> categoryNames = loadCategoryNames(categoryIds);
        List<ProductView> views = new ArrayList<>();
        for (Product product : products) {
            views.add(toView(product, categoryNames));
        }
        return views;
    }

    /**
     * 把单条商品实体转成展示对象，并现查分类名。
     * 详情、新增、修改返回单条时走这里。
     *
     * @param product 未删除商品。插入后立刻回查失败时可能为 null，这里按空对象处理
     * @return 带分类名的展示对象
     */
    private ProductView toView(Product product) {
        if (product == null) {
            return null;
        }
        Set<Long> categoryIds = new HashSet<>();
        if (product.getCategoryId() != null) {
            categoryIds.add(product.getCategoryId());
        }
        return toView(product, loadCategoryNames(categoryIds));
    }

    /**
     * 按已经查好的分类名映射组装 ProductView。
     * 商品表没有分类名这一列，所以只能在这里补上。
     *
     * @param product        商品实体
     * @param categoryNames  分类 id 到分类名。找不到时用说明文字，避免页面空白
     * @return 展示对象
     */
    private ProductView toView(Product product, Map<Long, String> categoryNames) {
        ProductView view = new ProductView();
        view.setId(product.getId());
        view.setCategoryId(product.getCategoryId());
        view.setName(product.getName());
        view.setPrice(product.getPrice());
        view.setStock(product.getStock());
        view.setStatus(product.getStatus());
        view.setCreatedAt(product.getCreatedAt());
        view.setUpdatedAt(product.getUpdatedAt());
        // 这一步开始禁止删除仍有商品的分类。历史数据里如果分类已经删掉，仍然给一句说明，页面不会空白。
        String categoryName = categoryNames.get(product.getCategoryId());
        view.setCategoryName(categoryName == null ? "分类已删除或不存在" : categoryName);
        return view;
    }

    /**
     * 按分类 id 批量查出未删除分类名。
     * selectByIds 会走 @TableLogic，已删除分类查不出来，map 里就没有这个 id。
     *
     * @param categoryIds 本页或当前商品用到的分类 id
     * @return 分类 id 到分类名。没有可查 id 时返回空 map
     */
    private Map<Long, String> loadCategoryNames(Set<Long> categoryIds) {
        Map<Long, String> names = new HashMap<>();
        if (categoryIds == null || categoryIds.isEmpty()) {
            return names;
        }
        List<Category> categories = categoryMapper.selectByIds(categoryIds);
        if (categories == null) {
            return names;
        }
        for (Category category : categories) {
            names.put(category.getId(), category.getName());
        }
        return names;
    }
}
