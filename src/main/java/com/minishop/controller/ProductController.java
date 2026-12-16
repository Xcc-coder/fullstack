package com.minishop.controller;

import com.minishop.dto.ApiErrorResult;
import com.minishop.dto.ProductCreateRequest;
import com.minishop.dto.ProductUpdateRequest;
import com.minishop.entity.Product;
import com.minishop.service.ProductService;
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
 * 商品接口。
 * <p>
 * 路径风格和分类保持一致：查询用 GET，提交用 POST，不用 PUT / DELETE。
 * 当前接口：
 * <ul>
 *   <li>GET /api/products/list</li>
 *   <li>POST /api/products/create</li>
 *   <li>POST /api/products/update</li>
 * </ul>
 * 删除、分页以后再补。
 * <p>
 * @Tag 把这些接口归到文档左侧的「商品」分组。
 */
@RestController
@Tag(name = "商品", description = "商品列表、新增、修改。查询 GET，提交 POST。")
@RequestMapping("/api/products")
public class ProductController {

    /**
     * 商品业务。Controller 只负责接请求、调 Service、把结果返回。
     */
    @Resource
    private ProductService productService;

    /**
     * 查询未删除商品列表。
     * GET /api/products/list
     * GET /api/products/list?categoryId=3
     * GET /api/products/list?status=1
     * GET /api/products/list?categoryId=3&status=1
     * <p>
     * 两个查询参数都是可选的。都不传时返回全部未删除商品。
     * 这一步不分页。没有数据时返回 []，HTTP 仍是 200。
     *
     * @param categoryId 可选，按分类筛选
     * @param status     可选，按上下架筛选
     * @return 未删除商品数组
     */
    @Operation(summary = "商品列表", description = "只返回 deleted = 0 的商品。categoryId、status 都是可选查询参数；都不传时返回全部未删除商品。不分页。")
    @GetMapping("/list")
    public List<Product> list(
            @Parameter(description = "可选。按分类 id 筛选", example = "3")
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            @Parameter(description = "可选。1 上架，0 下架", example = "1")
            @RequestParam(value = "status", required = false) Integer status) {
        return productService.listActive(categoryId, status);
    }

    /**
     * 新增商品。
     * POST /api/products/create
     * <p>
     * 字段校验失败返回 400。
     * categoryId 对应的分类不存在或已软删时返回 404，错误体和分类接口相同。
     *
     * @param request 请求体
     * @return 新建后的商品，含 id
     */
    @Operation(summary = "新增商品", description = "提交 categoryId、name、price、stock、status。status 不传时默认 1。成功返回带 id 的完整商品。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "新增成功", content = @Content(schema = @Schema(implementation = Product.class))),
            @ApiResponse(responseCode = "400", description = "字段校验失败，例如商品名为空、价格小于 0、状态不是 0 或 1"),
            @ApiResponse(responseCode = "404", description = "分类不存在或已删除", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @PostMapping("/create")
    public Product create(@Valid @RequestBody ProductCreateRequest request) {
        return productService.create(request);
    }

    /**
     * 修改商品。
     * POST /api/products/update
     * Body：{"id":1,"categoryId":3,"name":"无线鼠标","price":89.00,"stock":8,"status":1}
     * <p>
     * 字段校验失败返回 400。
     * 商品 id 不存在或已软删返回 404。
     * 分类不存在或已软删也返回 404。
     *
     * @param request 请求体
     * @return 更新后的完整商品
     */
    @Operation(summary = "修改商品", description = "用 POST 提交，不用 PUT。校验与新增相同。商品或分类不存在、已删除时返回 404。成功返回更新后的完整商品。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "修改成功", content = @Content(schema = @Schema(implementation = Product.class))),
            @ApiResponse(responseCode = "400", description = "字段校验失败"),
            @ApiResponse(responseCode = "404", description = "商品或分类不存在、已删除", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @PostMapping("/update")
    public Product update(@Valid @RequestBody ProductUpdateRequest request) {
        return productService.update(request);
    }
}
