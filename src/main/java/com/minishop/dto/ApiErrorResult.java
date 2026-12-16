package com.minishop.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 业务 404 的返回对象说明。
 * <p>
 * 真正返回仍由 ApiExceptionAdvice 组装 Map，字段同样是 status 和 message。
 * 这个类只给 Knife4j 当错误模型用，不改变异常处理逻辑。
 */
@Data
@Schema(description = "业务失败时的错误响应，字段为 status 和 message")
public class ApiErrorResult {

    /**
     * HTTP 语义上的业务状态，404 时这里也是 404。
     */
    @Schema(description = "状态码", example = "404")
    private Integer status;

    /**
     * 错误说明，例如：商品不存在或已删除，id=9
     */
    @Schema(description = "错误说明", example = "商品不存在或已删除，id=9")
    private String message;
}
