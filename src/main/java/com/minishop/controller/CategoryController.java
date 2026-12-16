package com.minishop.controller;

import com.minishop.dto.ApiErrorResult;
import com.minishop.dto.CategoryCreateRequest;
import com.minishop.dto.CategoryDeleteRequest;
import com.minishop.dto.CategoryDeleteResult;
import com.minishop.dto.CategoryUpdateRequest;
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
 * </ul>
 * 当前接口：
 * <ul>
 *   <li>GET /api/categories/list</li>
 *   <li>GET /api/categories/get?id=</li>
 *   <li>POST /api/categories/create</li>
 *   <li>POST /api/categories/update</li>
 *   <li>POST /api/categories/delete</li>
 * </ul>
 * 旧的 REST 路径已经去掉。校验、404、软删除行为保持不变。
 * <p>
 * @Tag 把下面这些接口归到文档左侧的「商品分类」分组。
 * @Operation 描述每一个接口。这些注解只影响文档，不改变路径和业务。
 */
@RestController
@Tag(name = "商品分类", description = "分类列表、详情、新增、修改、软删除。查询 GET，提交 POST。")
@RequestMapping("/api/categories")
public class CategoryController {

    /**
     * 分类业务。Controller 只负责接请求、调 Service、把结果返回。
     */
    @Resource
    private CategoryService categoryService;

    /**
     * 查询未删除分类列表。
     * GET /api/categories/list
     *
     * @return 未删除分类的 JSON 数组
     */
    @Operation(summary = "分类列表", description = "返回 deleted = 0 的分类，按 id 升序。没有数据时返回空数组 []。")
    @GetMapping("/list")
    public List<Category> list() {
        return categoryService.listActive();
    }

    /**
     * 按 id 查询一条分类。
     * GET /api/categories/get?id=3
     *
     * @param id 查询参数里的分类 id
     * @return 未删除的完整分类
     */
    @Operation(summary = "分类详情", description = "按查询参数 id 取一条未删除分类。id 缺失或不是数字时返回 400；不存在或已软删时返回 404。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查到分类", content = @Content(schema = @Schema(implementation = Category.class))),
            @ApiResponse(responseCode = "400", description = "缺少 id，或 id 不是数字"),
            @ApiResponse(responseCode = "404", description = "分类不存在或已删除", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @GetMapping("/get")
    public Category get(
            // @Parameter 说明查询参数 id 的含义，文档页会显示「分类 id」。
            @Parameter(description = "分类 id", required = true, example = "3")
            @RequestParam("id") Long id) {
        return categoryService.getActiveById(id);
    }

    /**
     * 新增分类。
     * POST /api/categories/create
     *
     * @param request 请求体，至少包含 name
     * @return 新建后的分类
     */
    @Operation(summary = "新增分类", description = "请求体只需要 name。成功后返回带 id 的完整分类。name 为空或超过 50 字时返回 400。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "新增成功", content = @Content(schema = @Schema(implementation = Category.class))),
            @ApiResponse(responseCode = "400", description = "name 为空、全是空格，或超过 50 个字符")
    })
    @PostMapping("/create")
    public Category create(@Valid @RequestBody CategoryCreateRequest request) {
        return categoryService.create(request);
    }

    /**
     * 修改分类名称。
     * POST /api/categories/update
     *
     * @param request 请求体，包含 id 和 name
     * @return 更新后的分类
     */
    @Operation(summary = "修改分类", description = "用 POST 提交，不用 PUT。请求体包含 id 和 name。校验失败 400；分类不存在或已删除 404。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "修改成功", content = @Content(schema = @Schema(implementation = Category.class))),
            @ApiResponse(responseCode = "400", description = "id 为空，或 name 不合法"),
            @ApiResponse(responseCode = "404", description = "分类不存在或已删除", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @PostMapping("/update")
    public Category update(@Valid @RequestBody CategoryUpdateRequest request) {
        return categoryService.update(request.getId(), request);
    }

    /**
     * 软删除分类。
     * POST /api/categories/delete
     *
     * @param request 请求体，包含 id
     * @return 含被删 id 的简单结果
     */
    @Operation(summary = "软删除分类", description = "用 POST 提交，不用 DELETE 方法。把 deleted 从 0 改成 1。id 不存在或已经删除时返回 404。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "软删除成功", content = @Content(schema = @Schema(implementation = CategoryDeleteResult.class))),
            @ApiResponse(responseCode = "400", description = "id 为空"),
            @ApiResponse(responseCode = "404", description = "分类不存在或已删除", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @PostMapping("/delete")
    public CategoryDeleteResult delete(@Valid @RequestBody CategoryDeleteRequest request) {
        Long deletedId = categoryService.delete(request.getId());

        // 字段仍是 id 和 message，和原先 Map 返回保持一致。
        CategoryDeleteResult body = new CategoryDeleteResult();
        body.setId(deletedId);
        body.setMessage("分类已软删除");
        return body;
    }
}
