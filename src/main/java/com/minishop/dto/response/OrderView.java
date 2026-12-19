package com.minishop.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 一笔订单的完整结果，给下单成功和订单详情共用。
 * <p>
 * 主表字段加上明细列表。没有明细时 items 为空数组，不要返回 null。
 * cartCleared 只在下单接口有意义：订单已经写入 MySQL 之后，Redis 购物车有没有清掉。
 * 查详情时这个字段为 null。
 */
@Data
@Schema(description = "订单详情")
public class OrderView {

    /**
     * 订单主键。
     */
    @Schema(description = "订单主键", example = "1")
    private Long id;

    /**
     * 订单号。页面优先展示这个，不要只给用户看自增 id。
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

    /**
     * 订单明细。按明细 id 从小到大。
     */
    @Schema(description = "订单明细")
    private List<OrderItemView> items;

    /**
     * 下单成功后，Redis 购物车是否已经清空。
     * true：购物车已空。false：订单已生成，但购物车没清掉，页面应提示用户核对。
     * 查详情时为 null。
     */
    @Schema(description = "下单后购物车是否已清空。查详情时为 null", example = "true")
    private Boolean cartCleared;
}
