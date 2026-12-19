package com.minishop.exception;

import com.minishop.dto.response.ApiResult;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;

import java.util.stream.Collectors;

/**
 * 把业务异常转成统一返回体。
 * <p>
 * @RestControllerAdvice 会拦截所有 @RestController 抛出的异常。
 * 没有它的话，找不到分类会变成默认的 500，页面也看不到中文 message。
 * <p>
 * 现在失败响应也走 { code, message, data }：
 * HTTP 状态仍是 400 / 401 / 403 / 404 / 500，JSON 里的 code 和 HTTP 状态对应，data 为 null。
 * 购物车和下单的业务拒绝（空车、下架、库存不足）走 400。删除分类时如果下面还有未删除商品，也走 400。购物车里没有这件商品、订单找不到走 404。Redis 不可用走 500。
 * 这样前端拦截器只要看 code，不必再解析 Spring 默认的 error、path、timestamp。
 * <p>
 * 按 id 查询、修改、删除分类时找不到分类，都会抛 CategoryNotFoundException，这里统一转成 404。
 * 新增、修改商品时，如果 categoryId 对应的分类不存在或已删除，走 CategoryNotFoundException，HTTP 404。
 * 查询、修改、删除商品时，如果商品 id 不存在或已删除，走 ProductNotFoundException，HTTP 404。
 * 查询、修改、删除用户或角色时，如果 id 不存在或已删除，分别走 UserNotFoundException、RoleNotFoundException，HTTP 404。
 * 字段校验失败、缺参数、类型不对、JSON 读不进去时，这里统一返回 400。
 */
// 只处理本项目业务 Controller。Knife4j / springdoc 的文档接口不走这里，避免文档页被统一返回体包住。
@RestControllerAdvice(basePackages = "com.minishop.controller")
public class ApiExceptionAdvice {

    /**
     * 分类找不到时返回 404。
     * JSON 例如：{"code":404,"message":"分类不存在或已删除，id=99","data":null}
     *
     * @param ex Service 抛出的未找到异常
     * @return 统一失败结果
     */
    @ExceptionHandler(CategoryNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiResult<Void> handleCategoryNotFound(CategoryNotFoundException ex) {
        return ApiResult.fail(404, ex.getMessage());
    }

    /**
     * 商品找不到时返回 404。
     * JSON 例如：{"code":404,"message":"商品不存在或已删除，id=9","data":null}
     *
     * @param ex Service 抛出的商品未找到异常
     * @return 统一失败结果
     */
    @ExceptionHandler(ProductNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiResult<Void> handleProductNotFound(ProductNotFoundException ex) {
        return ApiResult.fail(404, ex.getMessage());
    }

    /**
     * 用户找不到时返回 404。
     * JSON 例如：{"code":404,"message":"用户不存在或已删除，id=99","data":null}
     *
     * @param ex 用户未找到异常
     * @return 统一失败结果
     */
    @ExceptionHandler(UserNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiResult<Void> handleUserNotFound(UserNotFoundException ex) {
        return ApiResult.fail(404, ex.getMessage());
    }

    /**
     * 角色找不到时返回 404。
     * 给用户分配角色时，如果 roleId 无效，走的是 400，不会进这里。
     *
     * @param ex 角色未找到异常
     * @return 统一失败结果
     */
    @ExceptionHandler(RoleNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiResult<Void> handleRoleNotFound(RoleNotFoundException ex) {
        return ApiResult.fail(404, ex.getMessage());
    }

    /**
     * 请求体字段校验失败时返回 400。
     * 例如商品名为空、价格小于 0、库存小于 0、状态不是 0 或 1。
     *
     * @param ex Controller 上 @Valid 触发的校验异常
     * @return 统一失败结果
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResult<Void> handleValidation(MethodArgumentNotValidException ex) {
        // 把每个字段上的中文校验说明拼起来。页面直接显示这一句即可。
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .filter(text -> text != null && !text.isBlank())
                .distinct()
                .collect(Collectors.joining("；"));
        if (message.isBlank()) {
            message = "请求参数不正确";
        }
        return ApiResult.fail(400, message);
    }

    /**
     * JSON 读不进去时返回 400。
     * 例如价格写成了文字，或者请求体根本不是合法 JSON。
     *
     * @param ex Spring 解析请求体失败时抛出的异常
     * @return 统一失败结果
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResult<Void> handleUnreadable(HttpMessageNotReadableException ex) {
        return ApiResult.fail(400, "请求体格式不正确");
    }

    /**
     * 缺少必填查询参数时返回 400。
     * 例如 GET /api/products/get 没带 id。
     * 如果这里不接，Spring 会返回默认错误体，页面就对不上统一结构。
     *
     * @param ex 缺少请求参数
     * @return 统一失败结果
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResult<Void> handleMissingParam(MissingServletRequestParameterException ex) {
        String name = ex.getParameterName();
        String message = (name == null || name.isBlank()) ? "缺少必要参数" : ("缺少必要参数：" + name);
        return ApiResult.fail(400, message);
    }

    /**
     * 查询参数类型不对时返回 400。
     * 例如 id 写成了文字。
     *
     * @param ex 参数类型转换失败
     * @return 统一失败结果
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResult<Void> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String name = ex.getName();
        String message = (name == null || name.isBlank()) ? "参数类型不正确" : (name + " 必须是数字");
        return ApiResult.fail(400, message);
    }

    /**
     * 方法参数校验失败时返回 400。
     * 商品列表的 page、size 用 @Min、@Max，失败时走这里。
     * 如果这里不接，可能会被当成 500。
     *
     * @param ex 方法参数校验异常
     * @return 统一失败结果
     */
    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResult<Void> handleConstraint(ConstraintViolationException ex) {
        String message = ex.getConstraintViolations().stream()
                .map(ConstraintViolation::getMessage)
                .filter(text -> text != null && !text.isBlank())
                .distinct()
                .collect(Collectors.joining("；"));
        if (message.isBlank()) {
            message = "请求参数不正确";
        }
        return ApiResult.fail(400, message);
    }

    /**
     * Spring Boot 3 对 Controller 方法参数校验，有时抛 HandlerMethodValidationException。
     * 同样转成 400 和统一返回体，页面能看到「页码从 1 开始」这类说明。
     *
     * @param ex 方法参数校验异常
     * @return 统一失败结果
     */
    @ExceptionHandler(HandlerMethodValidationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResult<Void> handleMethodValidation(HandlerMethodValidationException ex) {
        String message = ex.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream())
                .map(error -> error.getDefaultMessage())
                .filter(text -> text != null && !text.isBlank())
                .distinct()
                .collect(Collectors.joining("；"));
        if (message.isBlank()) {
            message = "请求参数不正确";
        }
        return ApiResult.fail(400, message);
    }

    /**
     * 业务规则不允许时返回 400。
     * 例如购物车加入已下架商品，或购买数量超过库存。
     *
     * @param ex 业务拒绝异常
     * @return 统一失败结果
     */
    @ExceptionHandler(BadRequestException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResult<Void> handleBadRequest(BadRequestException ex) {
        return ApiResult.fail(400, ex.getMessage());
    }

    /**
     * 购物车里没有这件商品时返回 404。
     *
     * @param ex 购物车商品未找到异常
     * @return 统一失败结果
     */
    @ExceptionHandler(CartItemNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiResult<Void> handleCartItemNotFound(CartItemNotFoundException ex) {
        return ApiResult.fail(404, ex.getMessage());
    }

    /**
     * 订单找不到，或不属于当前用户时返回 404。
     * JSON 例如：{"code":404,"message":"订单不存在，id=99","data":null}
     *
     * @param ex 订单未找到异常
     * @return 统一失败结果
     */
    @ExceptionHandler(OrderNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiResult<Void> handleOrderNotFound(OrderNotFoundException ex) {
        return ApiResult.fail(404, ex.getMessage());
    }

    /**
     * 购物车读写 Redis 失败时返回 500。
     * 给用户看的说明用固定中文，不把 Redis 连接异常原文返回去。
     *
     * @param ex 购物车不可用异常
     * @return 统一失败结果
     */
    @ExceptionHandler(CartUnavailableException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ApiResult<Void> handleCartUnavailable(CartUnavailableException ex) {
        return ApiResult.fail(500, ex.getMessage());
    }

    /**
     * JWT 黑名单读写 Redis 失败时返回 500。
     * 退出登录如果没写进 Redis，不能告诉用户已经退出。
     *
     * @param ex JWT 黑名单不可用异常
     * @return 统一失败结果
     */
    @ExceptionHandler(JwtDenyUnavailableException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ApiResult<Void> handleJwtDenyUnavailable(JwtDenyUnavailableException ex) {
        return ApiResult.fail(500, ex.getMessage());
    }

    /**
     * 未登录或登录失败时返回 401。
     * 登录失败固定「用户名或密码错误」。缺少 token 时是「请先登录」。
     *
     * @param ex 未授权异常
     * @return 统一失败结果
     */
    @ExceptionHandler(UnauthorizedException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ApiResult<Void> handleUnauthorized(UnauthorizedException ex) {
        return ApiResult.fail(401, ex.getMessage());
    }

    /**
     * 已登录但没有权限时返回 403。
     * JSON 例如：{"code":403,"message":"没有权限执行此操作","data":null}
     * 权限拦截器多数情况下会自己写这个响应；业务代码如果再抛 ForbiddenException，也走这里。
     *
     * @param ex 无权限异常
     * @return 统一失败结果
     */
    @ExceptionHandler(ForbiddenException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ApiResult<Void> handleForbidden(ForbiddenException ex) {
        return ApiResult.fail(403, ex.getMessage());
    }

    /**
     * 其它未单独处理的异常也包成统一结构，避免再漏出 Spring 默认错误体。
     * 给用户看的说明用固定中文，不把内部堆栈写进 message。
     *
     * @param ex 未预期异常
     * @return 统一失败结果
     */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ApiResult<Void> handleUnknown(Exception ex) {
        return ApiResult.fail(500, "服务器内部错误");
    }
}
