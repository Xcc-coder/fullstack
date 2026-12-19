package com.minishop.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单列表里的一行摘要。
 * <p>
 * 列表不带明细，避免一页里查出大量 order_item。
 * 要点某一单时，再走 GET /api/orders/get 拿完整明细。
 */
@Data
@Schema(description = "订单列表行")
public class OrderSummaryView {

    /**
     * 订单主键。前端用它打开详情页。
     */
    @Schema(description = "订单主键", example = "1")
    private Long id;

    /**
     * 订单号。
     */
    @Schema(description = "订单号", example = "MS202612191430001234")
    private String orderNo;

    /**
     * 订单状态：10 待支付，40 已取消。
     */
    @Schema(description = "状态：10 待支付，40 已取消", example = "10")
    private Integer status;

    /**
     * 给人看的状态文字。
     */
    @Schema(description = "状态文字", example = "待支付")
    private String statusText;

    /**
     * 订单总金额。
     */
    @Schema(description = "订单总金额", example = "198.00")
    private BigDecimal totalAmount;

    /**
     * 订单总件数。
     */
    @Schema(description = "订单总件数", example = "2")
    private Integer totalQuantity;

    /**
     * 下单时间。
     */
    @Schema(description = "下单时间")
    private LocalDateTime createdAt;
}
