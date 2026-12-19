package com.minishop.exception;

/**
 * 请求本身能读懂，但业务规则不允许时抛出的异常。
 * <p>
 * 例如：商品已下架、购买数量超过库存、购物车是空的无法下单、订单已取消不能再取消。
 * 这类失败用 HTTP 400，和「字段没填」一样，都表示这次提交不能按原样执行。
 * 商品根本不存在时不要走这里，继续用 ProductNotFoundException，返回 404。
 */
public class BadRequestException extends RuntimeException {

    /**
     * @param message 给用户看的说明，例如「商品已下架」
     */
    public BadRequestException(String message) {
        super(message);
    }
}
