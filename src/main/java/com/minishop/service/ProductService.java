package com.minishop.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.minishop.dto.request.ProductCreateRequest;
import com.minishop.dto.response.ProductPageResult;
import com.minishop.dto.request.ProductUpdateRequest;
import com.minishop.entity.Category;
import com.minishop.entity.Product;
import com.minishop.exception.CategoryNotFoundException;
import com.minishop.exception.ProductNotFoundException;
import com.minishop.mapper.CategoryMapper;
import com.minishop.mapper.ProductMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 商品业务层。
 * <p>
 * 当前有五件事：分页查出未删除商品列表、按 id 查一条、新增、修改、按 id 删除。
 * 删除时内部仍把 deleted 改成 1，列表和详情只查未删除行。页面文案只写「删除」。
 * 分类列表仍是全量；只有商品列表分页。
 * 商品列表先查 Redis，未命中再查库并写入 5 分钟缓存。
 * 新增、修改、删除成功后清掉全部商品列表缓存 key。
 * Controller 不直接操作 Mapper，分类是否可用也在这里判断。
 */
@Service
public class ProductService {

    /**
     * 商品 Mapper，负责往 product 表插入和回查。
     */
    @Resource
    private ProductMapper productMapper;

    /**
     * 分类 Mapper。新增商品前要确认 categoryId 对应未删除分类。
     * 复用已有 CategoryMapper，不必为了商品再写一套分类查询。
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
     * 两个筛选都传时，条件同时生效。
     * <p>
     * 分页约定：
     * <ul>
     *   <li>page：页码，从 1 开始。Controller 默认 1。</li>
     *   <li>size：每页条数。Controller 默认 10，最大 50。</li>
     *   <li>total：符合筛选条件的总条数，由分页插件另查一次 COUNT。</li>
     *   <li>records：当前页商品。没有数据时是空列表。</li>
     *   <li>fromCache：true 来自 Redis，false 来自本次数据库查询。</li>
     * </ul>
     * MyBatis Plus 的 Page 页码也是从 1 开始，和接口约定一致。
     * <p>
     * 缓存：先按四个查询参数拼 key。命中直接返回。未命中查库，再写入 Redis，TTL 5 分钟。
     * Redis 不可用时 get 返回 null，这里照常查库，fromCache 为 false。
     *
     * @param categoryId 可选。按分类筛选；不传则不按分类过滤
     * @param status     可选。按上下架筛选；不传则不按状态过滤
     * @param page       页码，从 1 开始
     * @param size       每页条数
     * @return 分页结果，含 records / total / page / size / fromCache
     */
    public ProductPageResult listActive(Long categoryId, Integer status, long page, long size) {
        // 同一组 page / size / categoryId / status 共用一把 key。
        String cacheKey = productListCacheService.buildKey(categoryId, status, page, size);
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
        wrapper.orderByAsc(Product::getId);

        // Page 的第一个参数是页码，第二个参数是每页条数。
        // selectPage 会走分页插件：先查当前页 records，再查 total。
        Page<Product> mpPage = new Page<>(page, size);
        productMapper.selectPage(mpPage, wrapper);

        ProductPageResult result = new ProductPageResult();
        // records：当前页数据。插件查不到时给空列表，避免前端读到 null。
        result.setRecords(mpPage.getRecords() == null ? List.of() : mpPage.getRecords());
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
     * 按 id 查询一条未删除商品。
     * <p>
     * 只返回 deleted = 0 的行。id 不存在，或已经删除时，抛出 ProductNotFoundException，
     * 由 ApiExceptionAdvice 转成 HTTP 404。不要返回 null，否则调用方会以为查成功了。
     * 404 文案用「商品不存在或已删除」，给用户看时不写实现细节。
     *
     * @param id 查询参数里的商品 id
     * @return 完整商品，含 name、价格、库存、状态、时间
     */
    public Product getActiveById(Long id) {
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
     * 新增一条商品，并返回写入后的完整记录。
     * <p>
     * 分类校验失败时抛 CategoryNotFoundException，由现有 ApiExceptionAdvice 转成 HTTP 404。
     * 为什么用 404 而不是 400：请求体字段本身合法，但指向的分类不存在或已软删，语义是「找不到可用分类」，
     * 和分类详情、修改、删除找不到时保持一致，调用方可以用同一套 404 处理。
     *
     * @param request 已经通过字段校验的请求体
     * @return 新建后的商品，包含数据库生成的 id 和时间
     */
    public Product create(ProductCreateRequest request) {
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

        // 再查一次，把数据库生成的 createdAt / updatedAt 读回来。
        return productMapper.selectById(product.getId());
    }

    /**
     * 修改一条未删除商品，并返回更新后的完整记录。
     * <p>
     * 商品 id 不存在或已软删：抛 ProductNotFoundException，HTTP 404。
     * 分类不存在或已软删：抛 CategoryNotFoundException，HTTP 404。
     * 不能在更新 0 行之后还返回成功。
     *
     * @param request 已经通过字段校验的请求体
     * @return 更新后的商品
     */
    public Product update(ProductUpdateRequest request) {
        // Product 实体有 @TableLogic，selectById 只会查到 deleted = 0 的行。
        Product existing = productMapper.selectById(request.getId());
        if (existing == null) {
            throw new ProductNotFoundException(request.getId());
        }
        if (existing.getDeleted() != null && existing.getDeleted() != 0) {
            throw new ProductNotFoundException(request.getId());
        }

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

        // 再查一次，把 ON UPDATE 刷新后的 updatedAt 读回来。
        return productMapper.selectById(request.getId());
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
        // @TableLogic 会让 selectById 自动加上 deleted = 0。
        // id 不存在，或已经删过，这里都是 null。
        Product existing = productMapper.selectById(id);
        if (existing == null) {
            throw new ProductNotFoundException(id);
        }
        if (existing.getDeleted() != null && existing.getDeleted() != 0) {
            throw new ProductNotFoundException(id);
        }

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
}
