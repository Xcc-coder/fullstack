package com.minishop.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 健康检查的返回对象。
 * <p>
 * 字段和原先 Map 返回的 JSON 完全一致：status、app、message。
 * 改成这个类，只是为了让 Knife4j 能展示每个字段的中文说明，不改变接口行为。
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
