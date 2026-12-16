package com.minishop.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改分类时，前端传来的 JSON 请求体。
 * <p>
 * 路径里已经有分类 id，例如 PUT /api/categories/3，所以请求体不用再传 id。
 * 这一步只允许改名称，不改 deleted，也不改时间字段。
 * <p>
 * 示例 JSON：{"name":"家居生活"}
 */
@Data
public class CategoryUpdateRequest {

    /**
     * 新的分类名。
     * <p>
     * @NotBlank：不能是 null，也不能是空字符串或全是空格。
     * @Size(max = 50)：和表字段 VARCHAR(50) 对齐。
     * 真正写库前，Service 还会再 trim 一次，去掉首尾空格。
     */
    @NotBlank(message = "分类名不能为空")
    @Size(max = 50, message = "分类名最长 50 个字符")
    private String name;
}
