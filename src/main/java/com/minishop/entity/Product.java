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
 * 商品实体，对应数据库表 product。
 * <p>
 * 字段和表一一对应。数据库下划线命名会自动映射到 Java 驼峰，例如 category_id -> categoryId。
 * 列表、详情、新增、修改、删除都会用到这个实体，所以字段按表结构写全。
 * <p>
 * @Schema 只给 Knife4j 文档看，不改变 JSON 字段名，也不改变入库逻辑。
 */
@Data
@Schema(description = "商品")
@TableName("product")
public class Product {

    /**
     * 主键。对应表字段 id。插入时由 MySQL 自增生成。
     */
    @Schema(description = "商品主键", example = "1")
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 所属分类 id。对应表字段 category_id。
     * 新增和修改时都必须指向一条未删除分类。
     */
    @Schema(description = "所属分类 id", example = "3")
    private Long categoryId;

    /**
     * 商品名。对应表字段 name，最长 100 个字符。
     */
    @Schema(description = "商品名", example = "无线鼠标")
    private String name;

    /**
     * 价格。对应表字段 price，类型 DECIMAL(10,2)。
     * 金额不要用 double，Java 这边用 BigDecimal，避免精度丢失。
     */
    @Schema(description = "价格", example = "99.00")
    private BigDecimal price;

    /**
     * 库存。对应表字段 stock。
     */
    @Schema(description = "库存", example = "10")
    private Integer stock;

    /**
     * 上下架状态。对应表字段 status：1 上架，0 下架。
     */
    @Schema(description = "状态：1 上架，0 下架", example = "1")
    private Integer status;

    /**
     * 创建时间。对应表字段 created_at。
     * 新增时可以不填，数据库 DEFAULT CURRENT_TIMESTAMP 会自动写入。
     */
    @Schema(description = "创建时间", example = "2026-12-16T23:00:00")
    private LocalDateTime createdAt;

    /**
     * 更新时间。对应表字段 updated_at。
     */
    @Schema(description = "更新时间", example = "2026-12-16T23:00:00")
    private LocalDateTime updatedAt;

    /**
     * 逻辑删除标记。对应表字段 deleted：0 正常，1 已删。
     * 新增时固定写成 0。
     */
    @Schema(description = "删除标记：0 正常，1 已删", example = "0")
    @TableLogic
    private Integer deleted;
}
