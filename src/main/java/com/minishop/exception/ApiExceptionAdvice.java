package com.minishop.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 把业务异常转成明确的 HTTP 错误响应。
 * <p>
 * @RestControllerAdvice 会拦截所有 @RestController 抛出的异常。
 * 没有它的话，CategoryNotFoundException 会变成默认的 500，调用方看不出是「没找到」。
 * <p>
 * 按 id 查询、修改、删除分类时找不到分类，都会抛 CategoryNotFoundException，这里统一转成 404。
 * 新增商品时，如果 categoryId 对应的分类不存在或已软删，也走同一个 404。
 * 为什么商品新增用 404：请求字段本身合法，只是找不到可用分类，和分类详情找不到保持一致。
 * 参数校验失败仍走 Spring 默认的 400，先不收进这里。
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
}
