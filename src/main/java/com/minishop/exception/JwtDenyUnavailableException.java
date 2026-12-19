package com.minishop.exception;

/**
 * 读写 JWT 黑名单失败时抛出。
 * <p>
 * 退出登录要把 token 的 jti 写进 Redis。
 * 后续请求也要查这份黑名单，才能判断「这个 token 虽然没过期，但已经退出」。
 * Redis 不可用时不能假装退出成功，也不能假装 token 仍然有效。
 */
public class JwtDenyUnavailableException extends RuntimeException {

    /**
     * @param message 给用户看的说明
     * @param cause   底层 Redis 异常，只写进日志，不返回给前端
     */
    public JwtDenyUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
