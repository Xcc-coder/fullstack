package com.minishop.exception;

/**
 * 用户不存在，或已经逻辑删除时抛出的业务异常。
 * <p>
 * 管理端按 id 查询、修改、删除用户时，找不到未删除账号就走这里，最终 HTTP 404。
 * 登录失败不要用这个异常：登录仍返回「用户名或密码错误」，避免暴露某个用户名是否存在。
 */
public class UserNotFoundException extends RuntimeException {

    /**
     * @param id 调用方传来的用户 id
     */
    public UserNotFoundException(Long id) {
        super("用户不存在或已删除，id=" + id);
    }
}
