package com.minishop.exception;

/**
 * 商品不存在，或已经逻辑删除时抛出的业务异常。
 * <p>
 * 查询、修改、删除商品时，如果 id 找不到未删除商品，必须明确失败，不能假装成功。
 * 分类找不到仍用 CategoryNotFoundException，避免两种 404 混成同一句提示。
 */
public class ProductNotFoundException extends RuntimeException {

    /**
     * @param id 调用方传来的商品 id
     */
    public ProductNotFoundException(Long id) {
        super("商品不存在或已删除，id=" + id);
    }
}
