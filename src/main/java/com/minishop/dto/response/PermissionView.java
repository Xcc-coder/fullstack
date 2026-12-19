package com.minishop.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 返回给前端的权限信息。
 * 只带 code 和 name：前端按钮按 code 决定是否显示，调试页可以同时列出中文名。
 */
@Data
@Schema(description = "当前用户的一个权限点")
public class PermissionView {

    /**
     * 权限编码，例如 category:delete。
     */
    @Schema(description = "权限编码", example = "category:delete")
    private String code;

    /**
     * 权限显示名，例如 删除分类。
     */
    @Schema(description = "权限名", example = "删除分类")
    private String name;
}
