package com.minishop.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 购物车里的一行，给列表接口返回。
 * <p>
 * Redis Hash 里只存了商品 id 和数量。名称、价格、库存这些会变的字段，
 * 列表时再按商品 id 去 MySQL 查一次，避免购物车里留下过期价格。
 * <p>
 * available 表示这一行现在还能不能买：
 * 商品还在、已上架、并且库存不少于购买数量时为 true。
 * 商品已删、已下架或库存不够时为 false，页面可以提示用户删掉或改数量。
 */
@Data
@Schema(description = "购物车中的一件商品")
public class CartItemView {

    /**
     * 商品 id。对应 Redis Hash 的 field。
     */
    @Schema(description = "商品 id", example = "1")
    private Long productId;

    /**
     * 商品名。商品已删除时给一句说明，方便页面展示。
     */
    @Schema(description = "商品名", example = "无线鼠标")
    private String name;

    /**
     * 当前价格。商品已删除时为 null。
     */
    @Schema(description = "当前价格。商品已删除时为 null", example = "99.00")
    private BigDecimal price;

    /**
     * 当前库存。商品已删除时为 null。
     */
    @Schema(description = "当前库存。商品已删除时为 null", example = "10")
    private Integer stock;

    /**
     * 上下架状态：1 上架，0 下架。商品已删除时为 null。
     */
    @Schema(description = "状态：1 上架，0 下架。商品已删除时为 null", example = "1")
    private Integer status;

    /**
     * 购物车中的数量。对应 Redis Hash 的 value。
     */
    @Schema(description = "购买数量", example = "2")
    private Integer quantity;

    /**
     * 这一行当前能不能结算。
     * true：商品存在、已上架，且库存足够。
     * false：商品已删、已下架，或库存不够。
     */
    @Schema(description = "当前是否可购买", example = "true")
    private Boolean available;

    /**
     * 这一行小计：price × quantity。商品已删除、没有价格时为 null。
     */
    @Schema(description = "小计金额。没有价格时为 null", example = "198.00")
    private BigDecimal amount;
}
