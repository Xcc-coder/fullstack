package com.minishop.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新增分类时，前端传来的 JSON 请求体。
 * <p>
 * 为什么不直接用 Category 实体接请求：
 * <ul>
 *   <li>实体里有 id、createdAt、deleted 这些字段，新增时不该让调用方随便填。</li>
 *   <li>请求体只需要分类名。单独做一个请求对象，接口含义更清楚。</li>
 * </ul>
 * <p>
 * 示例 JSON：{"name":"家居日用"}
 * <p>
 * @Schema 只影响文档展示，校验规则仍由 @NotBlank、@Size 执行。
 */
@Data
@Schema(description = "新增分类请求")
public class CategoryCreateRequest {

    /**
     * 分类名。
     * <p>
     * @NotBlank：不能是 null，也不能是空字符串或全是空格。校验发生在进入 Controller 方法之前。
     * @Size(max = 50)：和表字段 VARCHAR(50) 对齐，避免超长名字写库失败。
     * 真正入库前，Service 还会再 trim 一次，去掉首尾空格。
     */
    @Schema(description = "分类名，不能为空，最长 50 个字符", example = "家居日用", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "分类名不能为空")
    @Size(max = 50, message = "分类名最长 50 个字符")
    private String name;
}
