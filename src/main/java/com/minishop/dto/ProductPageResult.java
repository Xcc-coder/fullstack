package com.minishop.dto;

import com.minishop.entity.Product;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 商品列表的分页结果。
 * <p>
 * 统一返回体的 data 不再直接放商品数组，改成这个对象。
 * 字段约定：
 * <ul>
 *   <li>records：当前页的商品。没有数据时是空数组，不是 null。</li>
 *   <li>total：符合筛选条件的总条数，不是当前页条数。</li>
 *   <li>page：当前页码，从 1 开始。</li>
 *   <li>size：每页条数。</li>
 * </ul>
 * 前端用 total 和 size 判断还有没有下一页。
 */
@Data
@Schema(description = "商品分页结果")
public class ProductPageResult {

    /**
     * 当前页商品。
     */
    @Schema(description = "当前页商品列表")
    private List<Product> records;

    /**
     * 符合条件的总条数。
     */
    @Schema(description = "符合筛选条件的总条数", example = "23")
    private Long total;

    /**
     * 当前页码，从 1 开始。
     */
    @Schema(description = "当前页码，从 1 开始", example = "1")
    private Long page;

    /**
     * 每页条数。
     */
    @Schema(description = "每页条数", example = "10")
    private Long size;
}
