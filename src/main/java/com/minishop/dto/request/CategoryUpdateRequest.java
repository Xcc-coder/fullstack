package com.minishop.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改分类时，前端传来的 JSON 请求体。
 * <p>
 * 现在约定：查询用 GET，提交用 POST。修改不再走 PUT，也不把 id 放进路径。
 * 所以 id 和 name 都放在请求体里，路径写成 POST /api/categories/update，一看就知道是改分类。
 * <p>
 * 示例 JSON：{"id":3,"name":"家居生活"}
 */
@Data
@Schema(description = "修改分类请求")
public class CategoryUpdateRequest {

    /**
     * 要修改的分类 id。
     * @NotNull：请求体里必须带 id，否则框架直接返回 400。
     */
    @Schema(description = "要修改的分类 id", example = "3", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "分类 id 不能为空")
    private Long id;

    /**
     * 新的分类名。
     * <p>
     * @NotBlank：不能是 null，也不能是空字符串或全是空格。
     * @Size(max = 50)：和表字段 VARCHAR(50) 对齐。
     * 真正写库前，Service 还会再 trim 一次，去掉首尾空格。
     */
    @Schema(description = "新的分类名，不能为空，最长 50 个字符", example = "家居生活", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "分类名不能为空")
    @Size(max = 50, message = "分类名最长 50 个字符")
    private String name;
}
