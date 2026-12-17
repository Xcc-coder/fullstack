package com.minishop.exception;

/**
 * 未登录，或登录失败时抛出的异常。
 * <p>
 * 登录失败和缺少 token 都走这里，由 ApiExceptionAdvice 转成 HTTP 401 和统一返回体。
 * 登录失败的 message 固定为「用户名或密码错误」，不区分用户不存在还是密码不对，
 * 避免把「这个用户名存在」泄露给调用方。
 */
public class UnauthorizedException extends RuntimeException {

    /**
     * @param message 给用户看的说明
     */
    public UnauthorizedException(String message) {
        super(message);
    }
}
