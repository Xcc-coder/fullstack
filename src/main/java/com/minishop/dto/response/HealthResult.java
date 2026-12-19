package com.minishop.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 健康检查的返回对象。
 * <p>
 * 字段仍是 status、app、message。
 * 统一返回体启用后，这个对象放在 data 里，不再单独作为最外层 JSON。
 */
@Data
// @Schema 告诉文档：这是一个响应模型，并给出整体说明。
@Schema(description = "健康检查结果")
public class HealthResult {

    /**
     * 进程存活标记。当前固定为 UP。
     */
    @Schema(description = "存活状态，当前固定为 UP", example = "UP")
    private String status;

    /**
     * 应用名，对应 spring.application.name。
     */
    @Schema(description = "应用名", example = "mini-shop")
    private String app;

    /**
     * 给人看的说明文字。
     */
    @Schema(description = "说明文字", example = "miniShop 已启动，分类列表见 GET /api/categories/list")
    private String message;
}
