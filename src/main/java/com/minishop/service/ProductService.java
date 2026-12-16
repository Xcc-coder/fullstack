package com.minishop.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.minishop.dto.ProductCreateRequest;
import com.minishop.dto.ProductUpdateRequest;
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
 * 当前有三件事：查出未删除商品列表、新增一条商品、修改一条未删除商品。
 * 删除、分页以后再写。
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
     * 查询未删除商品列表。
     * <p>
     * 只返回 deleted = 0 的行。没有查询参数时返回全部未删除商品。
     * categoryId 有值时，只返回该分类下的商品。
     * status 有值时，只返回该上架状态的商品：1 上架，0 下架。
     * 两个参数都传时，条件同时生效。
     * 这一步不分页，一次返回全部符合条件的行。
     *
     * @param categoryId 可选。按分类筛选；不传则不按分类过滤
     * @param status     可选。按上下架筛选；不传则不按状态过滤
     * @return 未删除商品，按 id 从小到大排列；没有数据时返回空列表
     */
    public List<Product> listActive(Long categoryId, Integer status) {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        // 明确只查正常商品。实体上有 @TableLogic，这里再写一次，读代码时能直接看到过滤条件。
        wrapper.eq(Product::getDeleted, 0);
        // categoryId 没传就不加这个条件，避免把「没筛选」误写成 category_id IS NULL。
        wrapper.eq(categoryId != null, Product::getCategoryId, categoryId);
        // status 没传就不加这个条件。传了才区分上架 / 下架。
        wrapper.eq(status != null, Product::getStatus, status);
        wrapper.orderByAsc(Product::getId);
        return productMapper.selectList(wrapper);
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

        // 再查一次，把 ON UPDATE 刷新后的 updatedAt 读回来。
        return productMapper.selectById(request.getId());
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
