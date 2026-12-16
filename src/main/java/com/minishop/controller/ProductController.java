package com.minishop.controller;

import com.minishop.dto.ApiErrorResult;
import com.minishop.dto.ProductCreateRequest;
import com.minishop.entity.Product;
import com.minishop.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 商品接口。
 * <p>
 * 路径风格和分类保持一致：查询用 GET，提交用 POST，不用 PUT / DELETE。
 * 这一步只提供新增：POST /api/products/create。
 * 列表、详情、修改、删除以后再补。
 * <p>
 * @Tag 把这个接口归到文档左侧的「商品」分组。
 */
@RestController
@Tag(name = "商品", description = "商品新增。查询 GET，提交 POST。当前只有 create。")
@RequestMapping("/api/products")
public class ProductController {

    /**
     * 商品业务。Controller 只负责接请求、调 Service、把结果返回。
     */
    @Resource
    private ProductService productService;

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
}
