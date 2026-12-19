package com.minishop.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 软删除角色时，前端传来的 JSON 请求体。
 * 路径是 POST /api/roles/delete，不用 DELETE 方法。
 */
@Data
@Schema(description = "删除角色请求")
public class RoleDeleteRequest {

    /**
     * 要软删除的角色 id。
     */
    @Schema(description = "要删除的角色 id", example = "3", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "角色 id 不能为空")
    private Long id;
}
