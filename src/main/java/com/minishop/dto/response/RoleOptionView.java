package com.minishop.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 管理端看到的角色摘要。
 * <p>
 * 比登录后 /api/auth/me 里的 RoleView 多一个 id。
 * 给用户勾选角色、在列表里展示「这个人属于哪些角色」时，前端要用 id 提交，不能只靠 code。
 */
@Data
@Schema(description = "带主键的角色摘要")
public class RoleOptionView {

    /**
     * 角色主键。提交 user_role 时用这个值。
     */
    @Schema(description = "角色主键", example = "1")
    private Long id;

    /**
     * 角色编码，例如 ADMIN。
     */
    @Schema(description = "角色编码", example = "ADMIN")
    private String code;

    /**
     * 角色显示名，例如 管理员。
     */
    @Schema(description = "角色名", example = "管理员")
    private String name;
}
