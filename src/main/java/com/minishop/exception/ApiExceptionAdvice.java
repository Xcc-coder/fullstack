package com.minishop.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 把业务异常转成明确的 HTTP 错误响应。
 * <p>
 * @RestControllerAdvice 会拦截所有 @RestController 抛出的异常。
 * 没有它的话，CategoryNotFoundException 会变成默认的 500，调用方看不出是「没找到」。
 * <p>
 * 按 id 查询、修改、删除分类时找不到分类，都会抛 CategoryNotFoundException，这里统一转成 404。
 * 新增、修改商品时，如果 categoryId 对应的分类不存在或已软删，走 CategoryNotFoundException，HTTP 404。
 * 查询、修改、删除商品时，如果商品 id 不存在或已删除，走 ProductNotFoundException，HTTP 404。
 * 为什么用 404：请求字段本身合法，只是找不到目标记录，和分类详情找不到保持一致。
 * 字段校验失败、JSON 读不进去时，这里统一返回 400，JSON 里带中文 message，方便页面直接显示。
 */
@RestControllerAdvice
public class ApiExceptionAdvice {

    /**
     * 分类找不到时返回 404。
     * <p>
     * @ResponseStatus 决定 HTTP 状态码是 404，不是 200。
     * 返回的 Map 会被写成 JSON，例如：
     * {"status":404,"message":"分类不存在或已删除，id=99"}
     *
     * @param ex Service 抛出的未找到异常
     * @return 给调用方看的错误 JSON
     */
    @ExceptionHandler(CategoryNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, Object> handleCategoryNotFound(CategoryNotFoundException ex) {
        // LinkedHashMap 保持字段顺序，方便对照。
        Map<String, Object> body = new LinkedHashMap<>();
        // 业务上也写一份 404，避免只看 JSON、不看 HTTP 状态码时漏掉。
        body.put("status", 404);
        // 异常消息里已经包含 id，这里原样返回。
        body.put("message", ex.getMessage());
        return body;
    }

    /**
     * 商品找不到时返回 404。
     * 返回 JSON 例如：{"status":404,"message":"商品不存在或已删除，id=9"}
     *
     * @param ex Service 抛出的商品未找到异常
     * @return 给调用方看的错误 JSON
     */
    @ExceptionHandler(ProductNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, Object> handleProductNotFound(ProductNotFoundException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", 404);
        body.put("message", ex.getMessage());
        return body;
    }

    /**
     * 请求体字段校验失败时返回 400。
     * 例如商品名为空、价格小于 0、库存小于 0、状态不是 0 或 1。
     * 返回 JSON 例如：{"status":400,"message":"商品名不能为空"}
     *
     * @param ex Controller 上 @Valid 触发的校验异常
     * @return 给调用方看的错误 JSON
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, Object> handleValidation(MethodArgumentNotValidException ex) {
        // 把每个字段上的中文校验说明拼起来。页面直接显示这一句即可。
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .filter(text -> text != null && !text.isBlank())
                .distinct()
                .collect(Collectors.joining("；"));
        if (message.isBlank()) {
            message = "请求参数不正确";
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", 400);
        body.put("message", message);
        return body;
    }

    /**
     * JSON 读不进去时返回 400。
     * 例如价格写成了文字，或者请求体根本不是合法 JSON。
     *
     * @param ex Spring 解析请求体失败时抛出的异常
     * @return 给调用方看的错误 JSON
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, Object> handleUnreadable(HttpMessageNotReadableException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", 400);
        body.put("message", "请求体格式不正确");
        return body;
    }
}
