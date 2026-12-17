package com.minishop.exception;

/**
 * 已登录，但当前角色没有该操作权限时抛出的异常。
 * <p>
 * 和 UnauthorizedException 分开：401 表示还没登录或 token 无效；
 * 403 表示已经认出是谁，只是不允许做这件事。
 * 权限拦截器通常直接写响应；如果业务代码里再抛这个异常，
 * ApiExceptionAdvice 也会转成 HTTP 403 和统一返回体。
 */
public class ForbiddenException extends RuntimeException {

    /**
     * @param message 给用户看的说明
     */
    public ForbiddenException(String message) {
        super(message);
    }
}
