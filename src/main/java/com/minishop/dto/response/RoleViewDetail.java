package com.minishop.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 管理端返回的角色详情。
 * <p>
 * 登录态里的 RoleView 只有 code、name。
 * 管理页还需要 id、时间，以及这个角色当前勾选了哪些权限。
 */
@Data
@Schema(description = "管理端角色详情")
public class RoleViewDetail {

    /**
     * 角色主键。
     */
    @Schema(description = "角色主键", example = "1")
    private Long id;

    /**
     * 角色编码。创建后不再修改，避免已经写进文档和口头约定的 ADMIN、VIEWER 对不上。
     */
    @Schema(description = "角色编码", example = "ADMIN")
    private String code;

    /**
     * 角色显示名。
     */
    @Schema(description = "角色名", example = "管理员")
    private String name;

    /**
     * 创建时间。
     */
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    /**
     * 更新时间。
     */
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;

    /**
     * 当前挂上的未删除权限。没有权限时返回空数组。
     */
    @Schema(description = "当前权限列表")
    private List<PermissionOptionView> permissions = new ArrayList<>();
}
