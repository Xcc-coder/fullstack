package com.minishop.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 声明「这个接口需要某个权限」。
 * <p>
 * 用法：加在 Controller 方法上，value 填权限编码，例如 category:delete。
 * 请求先经过登录拦截器确认已登录，再经过权限拦截器读取这个注解。
 * 当前用户没有对应权限时，返回 HTTP 403 和统一返回体，不再进入业务方法。
 * <p>
 * 选注解而不是在拦截器里写死 URL 对照表，是为了打开某个方法就能看见它要什么权限。
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RequirePermission {

    /**
     * 权限编码，必须和 permission.code、种子数据保持一致。
     *
     * @return 例如 category:list
     */
    String value();
}
