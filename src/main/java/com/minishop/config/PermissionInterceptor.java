package com.minishop.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.minishop.annotation.RequirePermission;
import com.minishop.dto.response.ApiResult;
import com.minishop.service.PermissionService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;

/**
 * 权限拦截器。
 * <p>
 * 登录拦截器已经确认「你是谁」之后，这里再确认「你能不能做这件事」。
 * 处理分类、商品、用户、角色、权限接口。每个业务方法都要写 @RequirePermission，
 * 读操作（列表、详情）也要写，这样只读角色和没有角色的账号差别清楚。
 * 用户、角色管理接口同样必须声明权限。viewer 登录后调用用户列表，应得到 403。
 * <p>
 * 没有权限时直接写统一返回体，HTTP 状态和 JSON 里的 code 都是 403，不再进入 Controller。
 * 未登录仍然由登录拦截器先返回 401。
 */
@Component
public class PermissionInterceptor implements HandlerInterceptor {

    /**
     * 没有权限时给用户看的说明。
     */
    public static final String FORBIDDEN_MESSAGE = "没有权限执行此操作";

    /**
     * 权限查询。
     */
    @Resource
    private PermissionService permissionService;

    /**
     * 把 403 JSON 写回浏览器。
     */
    @Resource
    private ObjectMapper objectMapper;

    /**
     * 进入 Controller 之前检查权限。
     *
     * @return true 放行；false 表示已经写了 403 响应
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        // 静态资源或文档路径如果误入这里，不是 Controller 方法，直接放行。
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        RequirePermission required = handlerMethod.getMethodAnnotation(RequirePermission.class);
        // 分类、商品、用户、角色、权限接口必须声明权限。漏写时按无权限处理，避免新接口忘了挂权限却被放行。
        if (required == null || required.value() == null || required.value().isBlank()) {
            writeForbidden(response);
            return false;
        }

        Long userId = parseUserId(request.getAttribute(AuthInterceptor.ATTR_USER_ID));
        if (userId == null || !permissionService.hasPermission(userId, required.value())) {
            writeForbidden(response);
            return false;
        }
        return true;
    }

    /**
     * 把登录拦截器放入的用户 id 转成 Long。
     *
     * @param raw 请求属性里的用户 id，JWT subject 存的是字符串
     * @return 解析成功的 id；格式不对时返回 null
     */
    private Long parseUserId(Object raw) {
        if (raw == null) {
            return null;
        }
        try {
            return Long.valueOf(String.valueOf(raw));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /**
     * 写出无权限的统一返回体。HTTP 状态和 JSON 里的 code 都是 403。
     *
     * @param response HTTP 响应
     */
    private void writeForbidden(HttpServletResponse response) throws Exception {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), ApiResult.fail(403, FORBIDDEN_MESSAGE));
    }
}
