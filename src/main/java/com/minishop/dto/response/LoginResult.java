package com.minishop.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 登录成功后放在统一返回体 data 里的对象。
 * <p>
 * token 给后续请求放进 Authorization 头。退出登录后这张 token 会进入 Redis 黑名单。
 * username 给页面顶栏显示。
 * roles、permissions 让登录成功后立刻知道当前能做什么。
 * 刷新页面后仍以 GET /api/auth/me 为准，避免只靠登录那一次的结果。
 * 不返回密码。
 */
@Data
@Schema(description = "登录成功结果")
public class LoginResult {

    /**
     * JWT。前端保存后，访问分类、商品、/api/auth/me、/api/auth/logout 时带上。
     * 退出成功后这张 token 进入 Redis 黑名单，不能再用。
     */
    @Schema(description = "登录 token", example = "eyJhbGciOiJIUzI1NiJ9...")
    private String token;

    /**
     * 当前登录名。
     */
    @Schema(description = "登录名", example = "admin")
    private String username;

    /**
     * 当前角色。
     */
    @Schema(description = "当前角色列表")
    private List<RoleView> roles = new ArrayList<>();

    /**
     * 当前权限。
     */
    @Schema(description = "当前权限列表")
    private List<PermissionView> permissions = new ArrayList<>();
}
