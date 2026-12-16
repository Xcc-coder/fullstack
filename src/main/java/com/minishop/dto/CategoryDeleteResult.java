package com.minishop.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 软删除成功后的返回对象。
 * <p>
 * 字段和原先 Map 返回的 JSON 完全一致：id、message。
 * 改成这个类，只是为了让文档能显示字段说明，不改变接口行为。
 */
@Data
@Schema(description = "分类软删除结果")
public class CategoryDeleteResult {

    /**
     * 被软删除的分类 id。
     */
    @Schema(description = "被软删除的分类 id", example = "3")
    private Long id;

    /**
     * 给人看的成功说明。
     */
    @Schema(description = "成功说明", example = "分类已软删除")
    private String message;
}
