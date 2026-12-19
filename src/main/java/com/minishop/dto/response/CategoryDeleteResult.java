package com.minishop.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 软删除成功后的返回对象。
 * <p>
 * 字段仍是 id、message。
 * 统一返回体启用后，这个对象放在 data 里。外层 message 也会写成「分类已删除」。
 */
@Data
@Schema(description = "分类删除结果")
public class CategoryDeleteResult {

    /**
     * 被软删除的分类 id。
     */
    @Schema(description = "被删除的分类 id", example = "3")
    private Long id;

    /**
     * 给人看的成功说明。
     */
    @Schema(description = "成功说明", example = "分类已删除")
    private String message;
}
