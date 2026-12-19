package com.minishop.controller;

import com.minishop.config.AuthInterceptor;
import com.minishop.dto.request.OrderCancelRequest;
import com.minishop.dto.response.ApiErrorResult;
import com.minishop.dto.response.ApiResult;
import com.minishop.dto.response.OrderPageResult;
import com.minishop.dto.response.OrderView;
import com.minishop.exception.UnauthorizedException;
import com.minishop.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 订单接口。
 * <p>
 * 路径风格和分类、商品、购物车保持一致：查询用 GET，提交用 POST。
 * 当前接口：
 * <ul>
 *   <li>POST /api/orders/create</li>
 *   <li>GET /api/orders/get?id=</li>
 *   <li>GET /api/orders/list</li>
 *   <li>POST /api/orders/cancel</li>
 * </ul>
 * 这些接口都要先登录。订单按当前用户隔离，不另挂商品管理权限。
 * 未登录返回 401。请求里不要传 userId。
 * <p>
 * 下单不接收商品列表。买什么、买几件，以当前用户 Redis 购物车为准。
 * 列表分页：page 从 1 开始，size 默认 10，最大 50。
 * 只有待支付订单可以取消。取消成功后库存加回。这一步不做支付。
 * <p>
 * @Validated 让方法参数上的 @Min、@Max 生效。
 */
@Validated
@RestController
@Tag(name = "订单", description = "当前登录用户提交、查看、取消自己的订单。查询 GET，提交 POST。")
@RequestMapping("/api/orders")
@SecurityRequirement(name = "bearerAuth")
public class OrderController {

    /**
     * 订单业务。Controller 只负责取当前用户、调 Service、包统一返回体。
     */
    @Resource
    private OrderService orderService;

    /**
     * 用当前用户的购物车提交订单。
     * POST /api/orders/create
     * 没有请求体。不要把购物车商品再传一遍，避免页面数据和 Redis 不一致。
     *
     * @param request 用来读取拦截器放入的用户 id
     * @return 统一返回体，data 为新订单
     */
    @Operation(summary = "提交订单", description = "需要登录。按当前用户的 Redis 购物车下单，不接收商品列表。成功后用条件更新扣减库存，状态为待支付，并尽量清空购物车。data 为订单详情，含 orderNo、明细和 cartCleared。购物车为空、商品下架或库存不足 400；商品不存在或已删除 404；未登录 401。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为新订单", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "400", description = "购物车为空、商品已下架或库存不足", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "404", description = "购物车中的商品不存在或已删除", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @PostMapping("/create")
    public ApiResult<OrderView> create(HttpServletRequest request) {
        return ApiResult.ok("订单已提交", orderService.create(currentUserId(request)));
    }

    /**
     * 查看当前用户自己的一笔订单。
     * GET /api/orders/get?id=1
     *
     * @param request 用来读取当前用户 id
     * @param id      订单 id
     * @return 统一返回体，data 为订单详情
     */
    @Operation(summary = "订单详情", description = "需要登录。只能查看自己的订单。订单不存在、已删除或不属于当前用户时 404。未登录 401。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为订单详情", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "400", description = "缺少 id，或 id 不是数字", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "404", description = "订单不存在", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @GetMapping("/get")
    public ApiResult<OrderView> get(
            HttpServletRequest request,
            @Parameter(description = "订单 id", required = true, example = "1")
            @RequestParam("id") Long id) {
        return ApiResult.ok(orderService.getOwn(currentUserId(request), id));
    }

    /**
     * 分页查询当前用户自己的订单。
     * GET /api/orders/list
     * GET /api/orders/list?status=10&page=1&size=10
     *
     * @param request 用来读取当前用户 id
     * @param status  可选。10 待支付，40 已取消
     * @param page    页码，从 1 开始
     * @param size    每页条数
     * @return 统一返回体，data 为分页结果
     */
    @Operation(summary = "订单列表", description = "需要登录。只返回当前用户自己的订单。data 为 { records, total, page, size }。page 从 1 开始，默认 1；size 默认 10，最大 50。status 可选：10 待支付，40 已取消。没有数据时 records 为 []。未登录 401。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为分页结果", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "400", description = "page、size 或 status 不合法", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @GetMapping("/list")
    public ApiResult<OrderPageResult> list(
            HttpServletRequest request,
            @Parameter(description = "可选。10 待支付，40 已取消", example = "10")
            @RequestParam(value = "status", required = false) Integer status,
            @Parameter(description = "页码，从 1 开始。不传默认 1", example = "1")
            @Min(value = 1, message = "页码从 1 开始")
            @RequestParam(value = "page", required = false, defaultValue = "1") Long page,
            @Parameter(description = "每页条数。不传默认 10，最大 50", example = "10")
            @Min(value = 1, message = "每页条数至少为 1")
            @Max(value = 50, message = "每页条数最多 50")
            @RequestParam(value = "size", required = false, defaultValue = "10") Long size) {
        return ApiResult.ok(orderService.listOwn(currentUserId(request), status, page, size));
    }

    /**
     * 取消当前用户自己的待支付订单。
     * POST /api/orders/cancel
     * Body：{"id":1}
     *
     * @param request 用来读取当前用户 id
     * @param body    请求体，包含订单 id
     * @return 统一返回体，data 为取消后的订单详情
     */
    @Operation(summary = "取消订单", description = "需要登录。只能取消自己的待支付订单。成功后状态变为已取消，并按明细把库存加回去。data 为取消后的订单详情。已取消或状态不允许取消时 400；订单不存在或不属于当前用户时 404；未登录 401。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为取消后的订单", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "400", description = "订单 id 为空、订单已取消，或当前状态不能取消", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "404", description = "订单不存在", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @PostMapping("/cancel")
    public ApiResult<OrderView> cancel(HttpServletRequest request, @Valid @RequestBody OrderCancelRequest body) {
        return ApiResult.ok("订单已取消", orderService.cancel(currentUserId(request), body.getId()));
    }

    /**
     * 从登录拦截器放入的请求属性里取出当前用户 id。
     *
     * @param request 当前请求
     * @return 当前登录用户 id
     */
    private Long currentUserId(HttpServletRequest request) {
        Object raw = request.getAttribute(AuthInterceptor.ATTR_USER_ID);
        if (raw == null) {
            throw new UnauthorizedException("请先登录");
        }
        try {
            return Long.valueOf(String.valueOf(raw));
        } catch (NumberFormatException ex) {
            throw new UnauthorizedException("请先登录");
        }
    }
}
