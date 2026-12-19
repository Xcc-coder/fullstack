package com.minishop.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 软删除用户时，前端传来的 JSON 请求体。
 * 路径是 POST /api/users/delete，不用 DELETE 方法。
 */
@Data
@Schema(description = "删除用户请求")
public class UserDeleteRequest {

    /**
     * 要软删除的用户 id。
     */
    @Schema(description = "要删除的用户 id", example = "3", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "用户 id 不能为空")
    private Long id;
}
