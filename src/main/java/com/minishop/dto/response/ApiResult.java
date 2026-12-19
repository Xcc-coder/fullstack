package com.minishop.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 业务接口的统一返回体。
 * <p>
 * 为什么要包一层：分类、商品、健康检查以前各自返回数组、对象或 Map。
 * 前端要分别判断 HTTP 状态、error、path，页面也容易把失败当成成功数据。
 * 现在成功和失败都用同一套字段：
 * <ul>
 *   <li>code：成功固定 200。失败用和 HTTP 状态对应的码，例如 400、401、404、500。</li>
 *   <li>message：给用户看的说明。成功默认「成功」，删除成功可以写成「商品已删除」。</li>
 *   <li>data：原来的业务对象，例如分类、商品、列表。没有数据或失败时为 null。</li>
 * </ul>
 * HTTP 状态码仍然保留。页面和拦截器优先看 JSON 里的 code 和 message。
 * <p>
 * Knife4j / springdoc 自己的 /doc.html、/v3/api-docs、/swagger-ui 不走这个包装，
 * 文档页才能继续打开原来的 OpenAPI JSON。
 *
 * @param <T> data 里原来的业务类型
 */
@Data
@Schema(description = "统一返回体。成功 code=200；失败 code 与 HTTP 状态对应。data 放原来的业务对象，没有数据时为 null。")
public class ApiResult<T> {

    /**
     * 成功业务码。选 200，是为了和常见 HTTP 成功状态一致，拦截器判断时不容易搞混。
     * 不选 0，避免和「空值 / 失败」的直觉冲突。
     */
    public static final int SUCCESS_CODE = 200;

    /**
     * 业务码。成功 200；失败常见为 400、401、403、404、500。
     */
    @Schema(description = "业务码。成功固定 200；失败用 400、401、403、404、500 等", example = "200")
    private Integer code;

    /**
     * 给人看的说明。页面失败提示直接用这一句。
     */
    @Schema(description = "给人看的说明", example = "成功")
    private String message;

    /**
     * 原来的业务对象。列表时是数组；失败或没有数据时为 null。
     */
    @Schema(description = "原来的业务对象。失败或没有数据时为 null")
    private T data;

    /**
     * 成功，message 用默认「成功」。
     *
     * @param data 原来的业务对象，列表没有数据时传空数组，不要传 null 冒充失败
     * @param <T>  业务类型
     * @return 统一成功结果
     */
    public static <T> ApiResult<T> ok(T data) {
        return ok("成功", data);
    }

    /**
     * 成功，并指定给人看的说明。删除接口用这个，message 写成「分类已删除」这类话。
     *
     * @param message 给人看的成功说明
     * @param data    原来的业务对象
     * @param <T>     业务类型
     * @return 统一成功结果
     */
    public static <T> ApiResult<T> ok(String message, T data) {
        ApiResult<T> result = new ApiResult<>();
        result.setCode(SUCCESS_CODE);
        result.setMessage(message);
        result.setData(data);
        return result;
    }

    /**
     * 失败。data 固定为 null，避免页面把错误对象当成业务数据。
     *
     * @param code    失败码，通常和 HTTP 状态一致
     * @param message 给用户看的失败说明
     * @param <T>     业务类型，失败时不会用到具体对象
     * @return 统一失败结果
     */
    public static <T> ApiResult<T> fail(int code, String message) {
        ApiResult<T> result = new ApiResult<>();
        result.setCode(code);
        result.setMessage(message);
        result.setData(null);
        return result;
    }
}
