package com.minishop.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 软删除角色成功后的返回对象。
 */
@Data
@Schema(description = "角色删除结果")
public class RoleDeleteResult {

    /**
     * 被软删除的角色 id。
     */
    @Schema(description = "被删除的角色 id", example = "3")
    private Long id;

    /**
     * 给人看的成功说明。
     */
    @Schema(description = "成功说明", example = "角色已删除")
    private String message;
}
