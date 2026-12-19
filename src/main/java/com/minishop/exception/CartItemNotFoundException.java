package com.minishop.exception;

/**
 * 当前用户的购物车里没有这件商品时抛出。
 * <p>
 * 修改数量、删除购物车商品前，都要先确认 Hash 里有这个 field。
 * 没有就明确失败，不要假装改成功或删成功。
 */
public class CartItemNotFoundException extends RuntimeException {

    /**
     * @param productId 调用方传来的商品 id
     */
    public CartItemNotFoundException(Long productId) {
        super("购物车中没有这件商品，productId=" + productId);
    }
}
