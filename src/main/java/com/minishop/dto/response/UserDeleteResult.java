package com.minishop.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 软删除用户成功后的返回对象。
 */
@Data
@Schema(description = "用户删除结果")
public class UserDeleteResult {

    /**
     * 被软删除的用户 id。
     */
    @Schema(description = "被删除的用户 id", example = "3")
    private Long id;

    /**
     * 给人看的成功说明。
     */
    @Schema(description = "成功说明", example = "用户已删除")
    private String message;
}
