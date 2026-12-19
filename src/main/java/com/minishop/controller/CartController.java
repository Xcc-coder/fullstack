package com.minishop.controller;

import com.minishop.config.AuthInterceptor;
import com.minishop.dto.response.ApiErrorResult;
import com.minishop.dto.response.ApiResult;
import com.minishop.dto.request.CartAddRequest;
import com.minishop.dto.request.CartDeleteRequest;
import com.minishop.dto.response.CartDeleteResult;
import com.minishop.dto.response.CartListResult;
import com.minishop.dto.request.CartUpdateRequest;
import com.minishop.exception.UnauthorizedException;
import com.minishop.service.CartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 购物车接口。
 * <p>
 * 路径风格和分类、商品保持一致：查询用 GET，提交用 POST，不用 PUT / DELETE。
 * 当前接口：
 * <ul>
 *   <li>GET /api/cart/list</li>
 *   <li>POST /api/cart/add</li>
 *   <li>POST /api/cart/update</li>
 *   <li>POST /api/cart/delete</li>
 * </ul>
 * 这些接口都要先登录。购物车按当前用户隔离，不另挂商品管理权限。
 * 未登录返回 401。请求体里不要传 userId。
 * <p>
 * 数据存在 Redis Hash，key 为 minishop:cart:{userId}。这一步不建购物车表。
 * 加入、修改成功后直接返回最新列表，方便对照数量和金额有没有变。
 */
@RestController
@Tag(name = "购物车", description = "当前登录用户的购物车。查询 GET，提交 POST。数据存在 Redis Hash。")
@RequestMapping("/api/cart")
@SecurityRequirement(name = "bearerAuth")
public class CartController {

    /**
     * 购物车业务。Controller 只负责取当前用户、调 Service、包统一返回体。
     */
    @Resource
    private CartService cartService;

    /**
     * 查询当前用户的购物车。
     * GET /api/cart/list
     *
     * @param request 用来读取拦截器放入的用户 id
     * @return 统一返回体，data 为购物车列表
     */
    @Operation(summary = "购物车列表", description = "需要登录。返回当前用户 Redis 购物车。没有商品时 items 为 []。名称、价格、库存来自当前商品表。商品已删、已下架或库存不够时 available=false。未登录 401。Redis 不可用时返回失败。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为购物车列表", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @GetMapping("/list")
    public ApiResult<CartListResult> list(HttpServletRequest request) {
        return ApiResult.ok(cartService.list(currentUserId(request)));
    }

    /**
     * 加入购物车。
     * POST /api/cart/add
     * Body：{"productId":1,"quantity":2}
     * 如果购物车里已经有这件商品，数量会累加。
     *
     * @param request     用来读取当前用户 id
     * @param body        商品 id 和本次增加的数量
     * @return 统一返回体，data 为加入后的购物车列表
     */
    @Operation(summary = "加入购物车", description = "需要登录。提交 productId 和 quantity。购物车已有该商品时数量累加。成功后 data 为最新购物车列表。商品不存在或已删除 404；已下架或库存不足 400；未登录 401。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为最新购物车列表", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "400", description = "数量不合法、商品已下架或库存不足", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "404", description = "商品不存在或已删除", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @PostMapping("/add")
    public ApiResult<CartListResult> add(HttpServletRequest request, @Valid @RequestBody CartAddRequest body) {
        return ApiResult.ok("已加入购物车", cartService.add(currentUserId(request), body));
    }

    /**
     * 修改购物车数量。
     * POST /api/cart/update
     * Body：{"productId":1,"quantity":5}
     * quantity 是改完之后的数量。
     *
     * @param request 用来读取当前用户 id
     * @param body    商品 id 和修改后的数量
     * @return 统一返回体，data 为修改后的购物车列表
     */
    @Operation(summary = "修改购物车数量", description = "需要登录。quantity 是修改后的数量，不是再增加多少。购物车里没有这件商品时 404。成功后 data 为最新购物车列表。商品已下架或库存不足 400；未登录 401。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为最新购物车列表", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "400", description = "数量不合法、商品已下架或库存不足", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "404", description = "购物车中没有这件商品，或商品不存在、已删除", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @PostMapping("/update")
    public ApiResult<CartListResult> update(HttpServletRequest request, @Valid @RequestBody CartUpdateRequest body) {
        return ApiResult.ok("购物车数量已更新", cartService.update(currentUserId(request), body));
    }

    /**
     * 从购物车删除一件商品。
     * POST /api/cart/delete
     * Body：{"productId":1}
     *
     * @param request 用来读取当前用户 id
     * @param body    请求体，包含 productId
     * @return 统一返回体
     */
    @Operation(summary = "删除购物车商品", description = "需要登录。只从当前用户的 Redis 购物车拿掉这一件，不改商品表。成功 message 为「已从购物车删除」。购物车里没有这件商品时 404；未登录 401。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为删除结果", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "400", description = "商品 id 为空", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "404", description = "购物车中没有这件商品", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @PostMapping("/delete")
    public ApiResult<CartDeleteResult> delete(HttpServletRequest request, @Valid @RequestBody CartDeleteRequest body) {
        Long productId = cartService.delete(currentUserId(request), body.getProductId());
        CartDeleteResult result = new CartDeleteResult();
        result.setProductId(productId);
        result.setMessage("已从购物车删除");
        return ApiResult.ok(result.getMessage(), result);
    }

    /**
     * 从登录拦截器放入的请求属性里取出当前用户 id。
     * JWT 的 subject 存的是字符串，这里转成 Long。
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
