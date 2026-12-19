package com.minishop.dto.response;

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
 *   <li>fromCache：本次列表是否来自 Redis。true 表示命中缓存，false 表示刚查过数据库。</li>
 * </ul>
 * 前端用 total 和 size 判断还有没有下一页，用 fromCache 显示「缓存」或「数据库」。
 */
@Data
@Schema(description = "商品分页结果。含 records / total / page / size，以及本次是否来自 Redis 的 fromCache。")
public class ProductPageResult {

    /**
     * 当前页商品。每一项都带 categoryName，页面可以直接显示分类名。
     */
    @Schema(description = "当前页商品列表，含分类名")
    private List<ProductView> records;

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

    /**
     * 本次列表数据来源。
     * true：Redis 命中，没有再查 product 表。
     * false：缓存未命中或 Redis 不可用，刚从数据库查出并尝试写入缓存。
     * 这个字段每次响应都会重新赋值，不表示「Redis 里永远是这份数据」。
     */
    @Schema(description = "本次是否来自 Redis 缓存。true 为缓存，false 为数据库", example = "false")
    private Boolean fromCache;
}
