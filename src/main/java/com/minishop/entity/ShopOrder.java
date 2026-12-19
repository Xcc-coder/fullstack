package com.minishop.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单主表实体，对应数据库表 shop_order。
 * <p>
 * 为什么不叫 Order：ORDER 是 SQL 关键字。表名用 shop_order，生成的 SQL 不必处处加反引号。
 * 一笔订单是一行；买了哪些商品在 order_item 里，不把商品列表塞进这一张表。
 * <p>
 * status：10 待支付，40 已取消。支付、发货后面再扩展，所以中间的 20、30 先留空。
 */
@Data
@Schema(description = "订单")
@TableName("shop_order")
public class ShopOrder {

    /**
     * 待支付。下单成功后立刻进入这个状态。
     * 用数字而不是中文，是为了以后加「已支付」「已取消」时只加常量，不必改列类型。
     */
    public static final int STATUS_PENDING_PAY = 10;

    /**
     * 已取消。只有待支付订单可以取消。取消成功后要把库存加回去。
     */
    public static final int STATUS_CANCELLED = 40;

    /**
     * 主键。对应表字段 id。插入时由 MySQL 自增生成。
     */
    @Schema(description = "订单主键", example = "1")
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 订单号。对应表字段 order_no。给人看，也方便以后对账。
     * 和自增 id 分开：id 是库内主键，order_no 是业务编号。
     */
    @Schema(description = "订单号", example = "MS202612191430001234")
    private String orderNo;

    /**
     * 下单用户 id。对应表字段 user_id。
     * 查询订单时必须核对这一列，避免看到别人的订单。
     */
    @Schema(description = "下单用户 id", example = "1")
    private Long userId;

    /**
     * 订单总金额。对应表字段 total_amount，类型 DECIMAL(10,2)。
     * 等于各明细小计之和。金额用 BigDecimal，不要用 double。
     */
    @Schema(description = "订单总金额", example = "198.00")
    private BigDecimal totalAmount;

    /**
     * 订单总件数。对应表字段 total_quantity。
     */
    @Schema(description = "订单总件数", example = "2")
    private Integer totalQuantity;

    /**
     * 订单状态。对应表字段 status：10 待支付，40 已取消。
     */
    @Schema(description = "状态：10 待支付，40 已取消", example = "10")
    private Integer status;

    /**
     * 创建时间。对应表字段 created_at。
     */
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    /**
     * 更新时间。对应表字段 updated_at。
     */
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;

    /**
     * 逻辑删除标记。对应表字段 deleted：0 正常，1 已删。
     */
    @Schema(description = "删除标记：0 正常，1 已删", example = "0")
    @TableLogic
    private Integer deleted;
}
