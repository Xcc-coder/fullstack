package com.minishop.config;

import jakarta.annotation.Resource;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 注册登录拦截器。
 * <p>
 * 拦截分类、商品全部接口，以及 /api/auth/me。
 * 列表也拦截，所以未登录打不开分类列表和商品列表。
 * 登录接口、健康检查、Knife4j 文档路径排除在外，文档页仍可直接打开。
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    /**
     * 登录拦截器。
     */
    @Resource
    private AuthInterceptor authInterceptor;

    /**
     * 配置拦截范围。
     *
     * @param registry 拦截器登记处
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/categories/**", "/api/products/**", "/api/auth/me")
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
                );
    }
}
