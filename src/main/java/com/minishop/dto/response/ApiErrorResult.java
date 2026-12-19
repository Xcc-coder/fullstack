package com.minishop.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 统一失败返回体的文档模型。
 * <p>
 * 真正返回由 ApiExceptionAdvice 组装 ApiResult，字段同样是 code、message、data。
 * 这个类只给 Knife4j 当失败响应说明用，data 在文档示例里是 null。
 */
@Data
@Schema(description = "统一失败返回体。code 与 HTTP 状态对应，data 为 null。")
public class ApiErrorResult {

    /**
     * 失败业务码，400、401、403 或 404 等。
     */
    @Schema(description = "失败业务码，与 HTTP 状态对应", example = "403")
    private Integer code;

    /**
     * 错误说明，例如：商品不存在或已删除，id=9
     */
    @Schema(description = "错误说明", example = "商品不存在或已删除，id=9")
    private String message;

    /**
     * 失败时没有业务对象。
     */
    @Schema(description = "失败时为 null", nullable = true)
    private Object data;
}
