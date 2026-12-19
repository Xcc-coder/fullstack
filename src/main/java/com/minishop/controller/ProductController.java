package com.minishop.controller;

import com.minishop.annotation.RequirePermission;
import com.minishop.dto.response.ApiErrorResult;
import com.minishop.dto.response.ApiResult;
import com.minishop.dto.request.ProductCreateRequest;
import com.minishop.dto.request.ProductDeleteRequest;
import com.minishop.dto.response.ProductDeleteResult;
import com.minishop.dto.response.ProductPageResult;
import com.minishop.dto.request.ProductUpdateRequest;
import com.minishop.dto.response.ProductView;
import com.minishop.service.ProductService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;

/**
 * 商品接口。
 * <p>
 * 路径风格和分类保持一致：查询用 GET，提交用 POST，不用 PUT / DELETE。
 * 成功和失败都返回统一结构 { code, message, data }。原来的商品对象放在 data 里。
 * 当前接口：
 * <ul>
 *   <li>GET /api/products/list</li>
 *   <li>GET /api/products/get?id=</li>
 *   <li>POST /api/products/create</li>
 *   <li>POST /api/products/update</li>
 *   <li>POST /api/products/delete</li>
 * </ul>
 * 商品列表分页：page 从 1 开始，size 默认 10，最大 50。
 * 列表可按 keyword 搜商品名。列表的 data 是 { records, total, page, size }，不再直接返回数组。
 * 列表、详情、新增、修改返回的商品都带 categoryName。
 * 这些接口都要先登录。每个方法再用 @RequirePermission 声明所需权限。
 * 读也挂权限：list 需要 product:list，get 需要 product:get。
 * 写操作分别需要 product:create、product:update、product:delete。
 * 未登录返回 401。已登录但没有对应权限返回 403。
 * <p>
 * @Tag 把这些接口归到文档左侧的「商品」分组。
 * @Validated 让方法参数上的 @Min、@Max、@Size 生效。
 */
@Validated
@RestController
@Tag(name = "商品", description = "商品列表、详情、新增、修改、删除。查询 GET，提交 POST。列表分页，成功响应为统一返回体。")
@RequestMapping("/api/products")
public class ProductController {

    /**
     * 商品业务。Controller 只负责接请求、调 Service、把结果包进统一返回体。
     */
    @Resource
    private ProductService productService;

    /**
     * 查询未删除商品列表。
     * GET /api/products/list
     * GET /api/products/list?categoryId=3
     * GET /api/products/list?status=1
     * GET /api/products/list?categoryId=3&status=1&page=1&size=10
     * GET /api/products/list?keyword=鼠标&page=1&size=10
     * <p>
     * categoryId、status、keyword 可选。page 从 1 开始，不传默认 1。size 不传默认 10，最大 50。
     * keyword 按商品名模糊匹配，最多 50 个字符。空白等于没搜索。
     * 没有数据时 data.records 为 []，total 为 0。records 里每一项都带 categoryName。
     * 同一组 page、size、categoryId、status、keyword 会先查 Redis。命中时 data.fromCache 为 true；
     * 未命中查库并写入缓存，fromCache 为 false。缓存 TTL 5 分钟。
     * 新增、修改、删除成功后会清掉商品列表相关缓存。
     *
     * @param categoryId 可选，按分类筛选
     * @param status     可选，按上下架筛选
     * @param keyword    可选，按商品名搜索
     * @param page       页码，从 1 开始
     * @param size       每页条数，默认 10，最大 50
     * @return 统一返回体，data 为分页结果
     */
    @Operation(summary = "商品列表", description = "需要登录，且需要权限 product:list。成功 code=200。data 为 { records, total, page, size, fromCache }。page 从 1 开始，默认 1；size 默认 10，最大 50。categoryId、status、keyword 可选。keyword 按商品名模糊搜索，最多 50 个字符。records 里每一项都带 categoryName。没有数据时 records 为 []。同一组查询参数会先读 Redis：命中时 fromCache=true；未命中查库后写入缓存，TTL 5 分钟，fromCache=false。新增、修改、删除成功后会清掉商品列表缓存。未登录 401；没有权限 403。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为分页结果，含 fromCache", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "400", description = "page 小于 1，size 不在 1 到 50，或关键字超过 50 个字符", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "403", description = "没有权限执行此操作", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @RequirePermission("product:list")
    @GetMapping("/list")
    public ApiResult<ProductPageResult> list(
            @Parameter(description = "可选。按分类 id 筛选", example = "3")
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            @Parameter(description = "可选。1 上架，0 下架", example = "1")
            @RequestParam(value = "status", required = false) Integer status,
            @Parameter(description = "可选。按商品名模糊搜索，最多 50 个字符", example = "鼠标")
            @Size(max = 50, message = "搜索关键字最多 50 个字符")
            @RequestParam(value = "keyword", required = false) String keyword,
            @Parameter(description = "页码，从 1 开始。不传默认 1", example = "1")
            @Min(value = 1, message = "页码从 1 开始")
            @RequestParam(value = "page", required = false, defaultValue = "1") Long page,
            @Parameter(description = "每页条数。不传默认 10，最大 50", example = "10")
            @Min(value = 1, message = "每页条数至少为 1")
            @Max(value = 50, message = "每页条数最多 50")
            @RequestParam(value = "size", required = false, defaultValue = "10") Long size) {
        return ApiResult.ok(productService.listActive(categoryId, status, keyword, page, size));
    }

    /**
     * 按 id 查询一条商品。
     * GET /api/products/get?id=1
     *
     * @param id 查询参数里的商品 id
     * @return 统一返回体，data 为未删除商品，含 categoryName
     */
    @Operation(summary = "商品详情", description = "需要登录，且需要权限 product:get。按查询参数 id 取一条未删除商品。成功时 data 为商品对象，含 categoryName。id 缺失或不是数字时返回 400；不存在或已删除时返回 404。未登录 401；没有权限 403。失败时 data 为 null。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为商品", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "400", description = "缺少 id，或 id 不是数字", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "403", description = "没有权限执行此操作", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "404", description = "商品不存在或已删除", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @RequirePermission("product:get")
    @GetMapping("/get")
    public ApiResult<ProductView> get(
            @Parameter(description = "商品 id", required = true, example = "1")
            @RequestParam("id") Long id) {
        return ApiResult.ok(productService.getActiveById(id));
    }

    /**
     * 新增商品。
     * POST /api/products/create
     * <p>
     * 字段校验失败返回 400。
     * categoryId 对应的分类不存在或已删除时返回 404，错误体和分类接口相同，都是统一返回体。
     *
     * @param request 请求体
     * @return 统一返回体，data 为新建后的商品，含 id 和 categoryName
     */
    @Operation(summary = "新增商品", description = "需要登录，且需要权限 product:create。提交 categoryId、name、price、stock、status。status 不传时默认 1。成功 code=200，data 为带 id 和 categoryName 的商品，并清理商品列表 Redis 缓存。未登录 401；没有权限 403。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为新建商品", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "400", description = "字段校验失败，例如商品名为空、价格小于 0、状态不是 0 或 1", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "403", description = "没有权限执行此操作", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "404", description = "分类不存在或已删除", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @RequirePermission("product:create")
    @PostMapping("/create")
    public ApiResult<ProductView> create(@Valid @RequestBody ProductCreateRequest request) {
        return ApiResult.ok(productService.create(request));
    }

    /**
     * 修改商品。
     * POST /api/products/update
     * Body：{"id":1,"categoryId":3,"name":"无线鼠标","price":89.00,"stock":8,"status":1}
     * <p>
     * 字段校验失败返回 400。
     * 商品 id 不存在或已删除返回 404。
     * 分类不存在或已删除也返回 404。
     *
     * @param request 请求体
     * @return 统一返回体，data 为更新后的商品，含 categoryName
     */
    @Operation(summary = "修改商品", description = "需要登录，且需要权限 product:update。用 POST 提交，不用 PUT。校验与新增相同。成功时 data 为更新后的商品，含 categoryName，并清理商品列表 Redis 缓存。未登录 401；没有权限 403；商品或分类不存在、已删除时返回 404。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为更新后的商品", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "400", description = "字段校验失败", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "403", description = "没有权限执行此操作", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "404", description = "商品或分类不存在、已删除", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @RequirePermission("product:update")
    @PostMapping("/update")
    public ApiResult<ProductView> update(@Valid @RequestBody ProductUpdateRequest request) {
        return ApiResult.ok(productService.update(request));
    }

    /**
     * 删除商品。
     * POST /api/products/delete
     * Body：{"id":1}
     * <p>
     * id 为空返回 400。
     * 商品不存在或已删除返回 404。
     * 成功时外层 message 为「商品已删除」，data 里仍有 id 和 message。
     *
     * @param request 请求体，包含 id
     * @return 统一返回体
     */
    @Operation(summary = "删除商品", description = "需要登录，且需要权限 product:delete。用 POST 提交，不用 DELETE 方法。请求体只需要 id。成功 code=200，message 为「商品已删除」，data 里有被删 id，并清理商品列表 Redis 缓存。未登录 401；没有权限 403；id 不存在或已经删除时返回 404。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为删除结果", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "400", description = "id 为空", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "403", description = "没有权限执行此操作", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "404", description = "商品不存在或已删除", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @RequirePermission("product:delete")
    @PostMapping("/delete")
    public ApiResult<ProductDeleteResult> delete(@Valid @RequestBody ProductDeleteRequest request) {
        Long deletedId = productService.delete(request.getId());

        ProductDeleteResult body = new ProductDeleteResult();
        body.setId(deletedId);
        // 给页面和文档看的成功说明，只写「删除」。
        body.setMessage("商品已删除");
        return ApiResult.ok(body.getMessage(), body);
    }
}
