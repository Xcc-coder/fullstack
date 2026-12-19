package com.minishop.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 登录后返回给前端的角色信息。
 * 只带 code 和 name：code 给程序判断，name 给页面显示。不返回数据库内部字段。
 * 管理端需要角色主键时，使用 RoleOptionView 或 RoleViewDetail。
 */
@Data
@Schema(description = "当前用户的一个角色")
public class RoleView {

    /**
     * 角色编码，例如 ADMIN、VIEWER。
     */
    @Schema(description = "角色编码", example = "ADMIN")
    private String code;

    /**
     * 角色显示名，例如 管理员。
     */
    @Schema(description = "角色名", example = "管理员")
    private String name;
}
