package com.minishop.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 当前登录用户的购物车列表。
 * <p>
 * 没有商品时 items 为空数组，不要返回 null。
 * totalQuantity 是各行数量之和。
 * totalAmount 只累计 available=true 且有价格的行，方便以后结算页直接用。
 */
@Data
@Schema(description = "购物车列表")
public class CartListResult {

    /**
     * 购物车明细。按商品 id 从小到大排列，方便对照 Redis 和页面。
     */
    @Schema(description = "购物车明细")
    private List<CartItemView> items;

    /**
     * 购物车里商品总件数，含当前不可购买的行。
     */
    @Schema(description = "商品总件数", example = "3")
    private Integer totalQuantity;

    /**
     * 当前可购买商品的金额合计。
     */
    @Schema(description = "可购买商品的金额合计", example = "198.00")
    private BigDecimal totalAmount;
}
