package com.minishop.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * GET /api/auth/me 成功时放在 data 里的对象。
 * 除了当前用户名，还带上角色和权限，方便前端按权限隐藏按钮，也方便调试页对照。
 * 没有角色或权限时返回空数组，不要返回 null。
 */
@Data
@Schema(description = "当前登录用户，含角色和权限")
public class AuthMeResult {

    /**
     * 当前登录名。
     */
    @Schema(description = "当前登录名", example = "admin")
    private String username;

    /**
     * 当前角色。管理员是 ADMIN，只读访客是 VIEWER。
     */
    @Schema(description = "当前角色列表")
    private List<RoleView> roles = new ArrayList<>();

    /**
     * 当前权限。前端按钮按这里的 code 决定是否显示。
     */
    @Schema(description = "当前权限列表")
    private List<PermissionView> permissions = new ArrayList<>();
}
