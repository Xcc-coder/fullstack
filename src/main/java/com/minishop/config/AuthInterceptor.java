package com.minishop.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.minishop.dto.response.ApiResult;
import com.minishop.entity.User;
import com.minishop.exception.JwtDenyUnavailableException;
import com.minishop.mapper.UserMapper;
import com.minishop.service.JwtDenyRedisService;
import io.jsonwebtoken.Claims;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;

/**
 * 登录拦截器。
 * <p>
 * 分类、商品、购物车、订单、用户、角色、权限接口，以及 GET /api/auth/me、POST /api/auth/logout，都要求已经登录。
 * 列表也要求登录：这一步没有公开商城首页，分类页、商品页、购物车和订单都按登录后使用。
 * 未登录、token 缺失、过期、签名不对，或 jti 已在 Redis 黑名单里时，直接写统一返回体，code=401，不再进入 Controller。
 * token 仍有效，但账号已经被软删除时，也按未登录处理。否则管理员删掉某个用户后，对方旧 token 还能继续调购物车、订单。
 * 登录通过后，分类、商品、用户、角色、权限接口还会再走权限拦截器。没有对应权限时返回 403，不是 401。
 * 购物车和订单只要求登录：每个用户只能操作自己的数据，不另挂商品管理权限。
 * <p>
 * 不拦截：
 * <ul>
 *   <li>POST /api/auth/login</li>
 *   <li>GET /health</li>
 *   <li>Knife4j / springdoc 文档路径，例如 /doc.html、/v3/api-docs、/swagger-ui</li>
 * </ul>
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    /**
     * 请求属性名。Controller 从这里取出当前用户名。
     */
    public static final String ATTR_USERNAME = "loginUsername";

    /**
     * 请求属性名。需要时可以取出当前用户 id。
     */
    public static final String ATTR_USER_ID = "loginUserId";

    /**
     * 请求属性名。退出登录时从这里取出当前 token。
     */
    public static final String ATTR_TOKEN = "loginToken";

    /**
     * 解析 token。
     */
    @Resource
    private JwtUtil jwtUtil;

    /**
     * 已退出 token 的 Redis 黑名单。
     */
    @Resource
    private JwtDenyRedisService jwtDenyRedisService;

    /**
     * 用户查询。token 校验通过后，再确认这个账号还在、且没有被软删除。
     */
    @Resource
    private UserMapper userMapper;

    /**
     * 把 401 JSON 写回浏览器。
     */
    @Resource
    private ObjectMapper objectMapper;

    /**
     * 进入 Controller 之前检查登录态。
     *
     * @return true 放行；false 表示已经写了 401 响应
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 浏览器跨域预检不带业务 token，这里直接放行。本项目前端走 Vite 代理，一般遇不到预检。
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String header = request.getHeader("Authorization");
        String token = extractBearer(header);
        if (token == null) {
            writeUnauthorized(response, "请先登录");
            return false;
        }

        try {
            Claims claims = jwtUtil.parseToken(token);
            String jti = claims.getId();
            // 旧 token 没有 jti，无法判断是否已经退出。这一步要求重新登录，拿到带 jti 的新 token。
            if (jti == null || jti.isBlank()) {
                writeUnauthorized(response, "请先登录");
                return false;
            }
            // 黑名单命中：签名和过期时间都还对，但这张 token 已经退出。
            if (jwtDenyRedisService.isDenied(jti)) {
                writeUnauthorized(response, "请先登录");
                return false;
            }
            Long userId = parseUserId(claims.getSubject());
            // 账号已删除，或 token 里的用户 id 对不上库，都按未登录处理。
            // 用户名以库里的为准。管理员改过登录名后，旧 token 仍可用，但 /me 会返回新名字。
            User user = userId == null ? null : userMapper.selectById(userId);
            if (user == null) {
                writeUnauthorized(response, "请先登录");
                return false;
            }
            request.setAttribute(ATTR_USER_ID, String.valueOf(user.getId()));
            request.setAttribute(ATTR_USERNAME, user.getUsername());
            request.setAttribute(ATTR_TOKEN, token);
            return true;
        } catch (JwtDenyUnavailableException ex) {
            // 查不了黑名单时不能放行，否则已退出的 token 会重新生效。
            writeUnauthorized(response, "登录校验暂时不可用，请确认 Redis 已启动");
            return false;
        } catch (Exception ex) {
            // 过期、伪造、格式不对，都按未登录处理，不把内部异常原文给用户。
            // 查用户表失败时也会落到这里。账号状态确认不了，就不能放行。
            writeUnauthorized(response, "请先登录");
            return false;
        }
    }

    /**
     * 从 Authorization 头取出 Bearer token。
     *
     * @param header 请求头原文
     * @return token；没有或格式不对时返回 null
     */
    private String extractBearer(String header) {
        if (header == null) {
            return null;
        }
        String value = header.trim();
        if (value.length() < 8 || !value.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return null;
        }
        String token = value.substring(7).trim();
        return token.isEmpty() ? null : token;
    }

    /**
     * 把 JWT subject 转成用户 id。
     *
     * @param raw token 里的 subject
     * @return 用户 id；格式不对时返回 null
     */
    private Long parseUserId(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(raw);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /**
     * 写出未登录的统一返回体。HTTP 状态和 JSON 里的 code 都是 401。
     *
     * @param response HTTP 响应
     * @param message  给用户看的说明
     */
    private void writeUnauthorized(HttpServletResponse response, String message) throws Exception {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), ApiResult.fail(401, message));
    }
}
