package com.minishop.service;

import com.minishop.dto.ProductCreateRequest;
import com.minishop.entity.Category;
import com.minishop.entity.Product;
import com.minishop.exception.CategoryNotFoundException;
import com.minishop.mapper.CategoryMapper;
import com.minishop.mapper.ProductMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 商品业务层。
 * <p>
 * 这一步只做新增。列表、修改、删除以后再写，不要提前堆进来。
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
        // 先确认分类可用。Category 实体有 @TableLogic，selectById 只会查到 deleted = 0 的行。
        // 分类不存在，或已经软删，这里都是 null。
        Category category = categoryMapper.selectById(request.getCategoryId());
        if (category == null) {
            throw new CategoryNotFoundException(request.getCategoryId());
        }
        // 再挡一层：即使以后有人关掉逻辑删除，已删分类也不能拿来挂商品。
        if (category.getDeleted() != null && category.getDeleted() != 0) {
            throw new CategoryNotFoundException(request.getCategoryId());
        }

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
}
