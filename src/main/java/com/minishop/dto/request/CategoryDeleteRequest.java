package com.minishop.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 软删除分类时，前端传来的 JSON 请求体。
 * <p>
 * 现在约定：提交类操作一律 POST，不用 DELETE。
 * 路径写成 POST /api/categories/delete，id 放在请求体里，例如 {"id":3}。
 * 真正执行的仍是软删除：把 deleted 从 0 改成 1，不是物理删行。
 */
@Data
@Schema(description = "删除分类请求")
public class CategoryDeleteRequest {

    /**
     * 要软删除的分类 id。
     * @NotNull：请求体里必须带 id，否则框架直接返回 400。
     */
    @Schema(description = "要删除的分类 id", example = "3", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "分类 id 不能为空")
    private Long id;
}
