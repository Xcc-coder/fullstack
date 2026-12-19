package com.minishop.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单明细实体，对应数据库表 order_item。
 * <p>
 * 一笔订单对应多行明细。每行记下买了哪件商品、买了几件。
 * product_name、product_price 是下单当时的快照：
 * 商品以后改名或改价，打开历史订单仍显示成交时的名字和价格。
 * <p>
 * 明细跟着订单走，这一步不单独做逻辑删除，所以没有 deleted 字段。
 */
@Data
@Schema(description = "订单明细")
@TableName("order_item")
public class OrderItem {

    /**
     * 主键。对应表字段 id。
     */
    @Schema(description = "明细主键", example = "1")
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 所属订单 id。对应表字段 order_id。
     */
    @Schema(description = "所属订单 id", example = "1")
    private Long orderId;

    /**
     * 商品 id。对应表字段 product_id。
     * 用来追溯买的是哪件商品；展示名称和价格以快照为准。
     */
    @Schema(description = "商品 id", example = "1")
    private Long productId;

    /**
     * 下单时的商品名快照。对应表字段 product_name。
     */
    @Schema(description = "下单时的商品名", example = "无线鼠标")
    private String productName;

    /**
     * 下单时的单价快照。对应表字段 product_price。
     */
    @Schema(description = "下单时的单价", example = "99.00")
    private BigDecimal productPrice;

    /**
     * 购买数量。对应表字段 quantity。
     */
    @Schema(description = "购买数量", example = "2")
    private Integer quantity;

    /**
     * 小计：单价 × 数量。对应表字段 amount。
     */
    @Schema(description = "小计金额", example = "198.00")
    private BigDecimal amount;

    /**
     * 创建时间。对应表字段 created_at。
     */
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;
}
