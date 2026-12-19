package com.minishop.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 订单详情里的一行商品。
 * <p>
 * 名称和单价来自下单快照，不是打开订单时再去商品表现查。
 * 所以商品后来改价，这一行仍显示成交价。
 */
@Data
@Schema(description = "订单明细")
public class OrderItemView {

    /**
     * 商品 id。用来对照当初买的是哪件商品。
     */
    @Schema(description = "商品 id", example = "1")
    private Long productId;

    /**
     * 下单时的商品名。
     */
    @Schema(description = "下单时的商品名", example = "无线鼠标")
    private String productName;

    /**
     * 下单时的单价。
     */
    @Schema(description = "下单时的单价", example = "99.00")
    private BigDecimal productPrice;

    /**
     * 购买数量。
     */
    @Schema(description = "购买数量", example = "2")
    private Integer quantity;

    /**
     * 小计：单价 × 数量。
     */
    @Schema(description = "小计金额", example = "198.00")
    private BigDecimal amount;
}
