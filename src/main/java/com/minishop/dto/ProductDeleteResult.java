package com.minishop.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 删除商品成功后的返回对象。
 * <p>
 * 字段和分类删除接口保持一致：id、message。
 * message 给页面直接显示，文字用「删除」，不要写实现细节。
 */
@Data
@Schema(description = "商品删除结果")
public class ProductDeleteResult {

    /**
     * 被删除的商品 id。
     */
    @Schema(description = "被删除的商品 id", example = "1")
    private Long id;

    /**
     * 给人看的成功说明。
     */
    @Schema(description = "成功说明", example = "商品已删除")
    private String message;
}
