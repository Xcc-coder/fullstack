package com.minishop.exception;

/**
 * 订单不存在，或不属于当前登录用户时抛出的业务异常。
 * <p>
 * 查别人的订单也走「找不到」，不要改成 403。
 * 如果返回 403，调用方能推断「这个 id 存在，只是不是你的」。
 * 统一说找不到，页面提示更简单，也不泄露别人有没有下过这单。
 */
public class OrderNotFoundException extends RuntimeException {

    /**
     * @param id 调用方传来的订单 id
     */
    public OrderNotFoundException(Long id) {
        super("订单不存在，id=" + id);
    }
}
