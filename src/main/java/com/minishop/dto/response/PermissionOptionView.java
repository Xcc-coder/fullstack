package com.minishop.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 管理端看到的权限点。
 * <p>
 * 比 /api/auth/me 里的 PermissionView 多一个 id。
 * 给角色勾选权限时，前端提交 permissionIds，必须用这个主键。
 * 权限编码仍然给程序判断，中文名给人看。
 */
@Data
@Schema(description = "带主键的权限点")
public class PermissionOptionView {

    /**
     * 权限主键。
     */
    @Schema(description = "权限主键", example = "5")
    private Long id;

    /**
     * 权限编码，例如 user:list。
     */
    @Schema(description = "权限编码", example = "user:list")
    private String code;

    /**
     * 权限显示名，例如 查看用户列表。
     */
    @Schema(description = "权限名", example = "查看用户列表")
    private String name;
}
