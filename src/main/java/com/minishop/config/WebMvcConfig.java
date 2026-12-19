package com.minishop.config;

import jakarta.annotation.Resource;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 注册登录拦截器和权限拦截器。
 * <p>
 * 登录拦截器覆盖分类、商品、购物车、订单、用户、角色、权限全部接口，以及 /api/auth/me、/api/auth/logout。
 * 列表也拦截，所以未登录打不开分类列表、商品列表、购物车和订单。
 * 权限拦截器覆盖分类、商品、用户、角色、权限接口。购物车和订单是当前用户自己的数据，只要求登录。
 * /api/auth/me、/api/auth/logout 也只要求登录，不要求额外权限。
 * 登录接口、健康检查、Knife4j 文档路径排除在外，文档页仍可直接打开。
 * <p>
 * 拦截器顺序：先登录，后权限。未登录先返回 401；已登录但没权限再返回 403。
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    /**
     * 登录拦截器。
     */
    @Resource
    private AuthInterceptor authInterceptor;

    /**
     * 权限拦截器。
     */
    @Resource
    private PermissionInterceptor permissionInterceptor;

    /**
     * 配置拦截范围和顺序。
     *
     * @param registry 拦截器登记处
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/categories/**", "/api/products/**", "/api/cart/**", "/api/orders/**",
                        "/api/users/**", "/api/roles/**", "/api/permissions/**",
                        "/api/auth/me", "/api/auth/logout")
                .excludePathPatterns(
                        "/api/auth/login",
                        "/health",
                        "/doc.html",
                        "/doc.html/**",
                        "/v3/api-docs",
                        "/v3/api-docs/**",
                        "/swagger-ui.html",
                        "/swagger-ui/**",
                        "/swagger/**",
                        "/webjars/**",
                        "/favicon.ico"
                )
                .order(1);

        // 权限检查放在登录之后。order 数字越小越先执行。
        registry.addInterceptor(permissionInterceptor)
                .addPathPatterns("/api/categories/**", "/api/products/**",
                        "/api/users/**", "/api/roles/**", "/api/permissions/**")
                .order(2);
    }
}
