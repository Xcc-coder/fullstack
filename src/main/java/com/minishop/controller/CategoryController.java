package com.minishop.controller;

import com.minishop.annotation.RequirePermission;
import com.minishop.dto.response.ApiErrorResult;
import com.minishop.dto.response.ApiResult;
import com.minishop.dto.request.CategoryCreateRequest;
import com.minishop.dto.request.CategoryDeleteRequest;
import com.minishop.dto.response.CategoryDeleteResult;
import com.minishop.dto.request.CategoryUpdateRequest;
import com.minishop.entity.Category;
import com.minishop.service.CategoryService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 分类接口。
 * <p>
 * 设计约定：不为了 REST 而 REST。
 * <ul>
 *   <li>所有查询用 GET，数据提交用 POST。</li>
 *   <li>不用 PUT、DELETE。浏览器、部分代理和调试工具对这两种方法支持不一致，统一 POST 更好排查。</li>
 *   <li>路径名直接写出动作：list / get / create / update / delete，看到地址就知道在干什么。</li>
 *   <li>成功和失败都返回统一结构 { code, message, data }。原来的分类对象放在 data 里。</li>
 * </ul>
 * 当前接口：
 * <ul>
 *   <li>GET /api/categories/list</li>
 *   <li>GET /api/categories/get?id=</li>
 *   <li>POST /api/categories/create</li>
 *   <li>POST /api/categories/update</li>
 *   <li>POST /api/categories/delete</li>
 * </ul>
 * 旧的 REST 路径已经去掉。校验和 404 的业务规则保持不变，只是 JSON 外壳换成统一返回体。
 * 这些接口都要先登录。每个方法再用 @RequirePermission 声明所需权限。
 * 读也挂权限：list 需要 category:list，get 需要 category:get。
 * 写操作分别需要 category:create、category:update、category:delete。
 * 未登录返回 401。已登录但没有对应权限返回 403。
 * <p>
 * @Tag 把下面这些接口归到文档左侧的「商品分类」分组。
 * @Operation 描述每一个接口。这些注解只影响文档，不改变路径和业务。
 */
@RestController
@Tag(name = "商品分类", description = "分类列表、详情、新增、修改、删除。查询 GET，提交 POST。成功响应为统一返回体。")
@RequestMapping("/api/categories")
public class CategoryController {

    /**
     * 分类业务。Controller 只负责接请求、调 Service、把结果包进统一返回体。
     */
    @Resource
    private CategoryService categoryService;

    /**
     * 查询未删除分类列表。
     * GET /api/categories/list
     *
     * @return 统一返回体，data 为未删除分类数组；没有数据时 data 为 []
     */
    @Operation(summary = "分类列表", description = "需要登录，且需要权限 category:list。成功 code=200，data 为 deleted = 0 的分类数组，按 id 升序。没有数据时 data 为 []。未登录 401；没有权限 403。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为分类数组", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "403", description = "没有权限执行此操作", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @RequirePermission("category:list")
    @GetMapping("/list")
    public ApiResult<List<Category>> list() {
        return ApiResult.ok(categoryService.listActive());
    }

    /**
     * 按 id 查询一条分类。
     * GET /api/categories/get?id=3
     *
     * @param id 查询参数里的分类 id
     * @return 统一返回体，data 为未删除的完整分类
     */
    @Operation(summary = "分类详情", description = "需要登录，且需要权限 category:get。按查询参数 id 取一条未删除分类。成功时 data 为分类对象。id 缺失或不是数字时返回 400；不存在或已删除时返回 404。未登录 401；没有权限 403。失败时 data 为 null。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为分类", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "400", description = "缺少 id，或 id 不是数字", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "403", description = "没有权限执行此操作", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "404", description = "分类不存在或已删除", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @RequirePermission("category:get")
    @GetMapping("/get")
    public ApiResult<Category> get(
            // @Parameter 说明查询参数 id 的含义，文档页会显示「分类 id」。
            @Parameter(description = "分类 id", required = true, example = "3")
            @RequestParam("id") Long id) {
        return ApiResult.ok(categoryService.getActiveById(id));
    }

    /**
     * 新增分类。
     * POST /api/categories/create
     *
     * @param request 请求体，至少包含 name
     * @return 统一返回体，data 为新建后的分类
     */
    @Operation(summary = "新增分类", description = "需要登录，且需要权限 category:create。请求体只需要 name。成功 code=200，data 为带 id 的完整分类。name 为空或超过 50 字时返回 400。未登录 401；没有权限 403。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为新建分类", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "400", description = "name 为空、全是空格，或超过 50 个字符", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "403", description = "没有权限执行此操作", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @RequirePermission("category:create")
    @PostMapping("/create")
    public ApiResult<Category> create(@Valid @RequestBody CategoryCreateRequest request) {
        return ApiResult.ok(categoryService.create(request));
    }

    /**
     * 修改分类名称。
     * POST /api/categories/update
     *
     * @param request 请求体，包含 id 和 name
     * @return 统一返回体，data 为更新后的分类
     */
    @Operation(summary = "修改分类", description = "需要登录，且需要权限 category:update。用 POST 提交，不用 PUT。请求体包含 id 和 name。成功时 data 为更新后的分类。校验失败 400；未登录 401；没有权限 403；分类不存在或已删除 404。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为更新后的分类", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "400", description = "id 为空，或 name 不合法", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "403", description = "没有权限执行此操作", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "404", description = "分类不存在或已删除", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @RequirePermission("category:update")
    @PostMapping("/update")
    public ApiResult<Category> update(@Valid @RequestBody CategoryUpdateRequest request) {
        return ApiResult.ok(categoryService.update(request.getId(), request));
    }

    /**
     * 删除分类。
     * POST /api/categories/delete
     * <p>
     * 分类下还有未删除商品时不能删，返回 400，message 为「该分类下还有商品，不能删除」。
     * 需要先把这些商品改到别的分类，或先删除商品，才能删这个分类。
     *
     * @param request 请求体，包含 id
     * @return 统一返回体，message 为「分类已删除」，data 里仍有 id 和 message
     */
    @Operation(summary = "删除分类", description = "需要登录，且需要权限 category:delete。用 POST 提交，不用 DELETE 方法。请求体只需要 id。分类下还有未删除商品时返回 400，message 为「该分类下还有商品，不能删除」。成功 code=200，message 为「分类已删除」，data 里有被删 id。未登录 401；没有权限 403；id 不存在或已经删除时返回 404。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为删除结果", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "400", description = "id 为空，或该分类下还有商品", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "403", description = "没有权限执行此操作", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "404", description = "分类不存在或已删除", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @RequirePermission("category:delete")
    @PostMapping("/delete")
    public ApiResult<CategoryDeleteResult> delete(@Valid @RequestBody CategoryDeleteRequest request) {
        Long deletedId = categoryService.delete(request.getId());

        // 原来的删除结果仍放在 data 里，方便对照旧字段。
        CategoryDeleteResult body = new CategoryDeleteResult();
        body.setId(deletedId);
        body.setMessage("分类已删除");
        // 外层 message 也写成给人看的成功说明，页面可以直接显示。
        return ApiResult.ok(body.getMessage(), body);
    }
}
