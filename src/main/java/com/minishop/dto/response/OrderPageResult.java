package com.minishop.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 当前登录用户的订单分页结果。
 * <p>
 * 字段约定和商品分页相近：
 * <ul>
 *   <li>records：当前页订单摘要。没有数据时是空数组，不是 null。</li>
 *   <li>total：当前用户符合筛选条件的总条数。</li>
 *   <li>page：当前页码，从 1 开始。</li>
 *   <li>size：每页条数。</li>
 * </ul>
 * 订单列表这一步不走 Redis 缓存，所以没有 fromCache。
 */
@Data
@Schema(description = "订单分页结果")
public class OrderPageResult {

    /**
     * 当前页订单。
     */
    @Schema(description = "当前页订单列表")
    private List<OrderSummaryView> records;

    /**
     * 符合条件的总条数。
     */
    @Schema(description = "符合筛选条件的总条数", example = "3")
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
