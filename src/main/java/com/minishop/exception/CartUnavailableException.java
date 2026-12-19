package com.minishop.exception;

/**
 * 购物车读写 Redis 失败时抛出。
 * <p>
 * 商品列表缓存失败可以退回查数据库，因为数据库里还有一份完整数据。
 * 购物车这一步只存在 Redis Hash 里，Redis 不可用时没有第二份数据可退，
 * 必须明确告诉调用方：购物车暂时不可用。
 */
public class CartUnavailableException extends RuntimeException {

    /**
     * @param message 给用户看的说明
     * @param cause   底层 Redis 异常，只写进日志，不返回给前端
     */
    public CartUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
