package com.minishop.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 返回给前端的商品信息。
 * <p>
 * 以前列表和详情直接返回 Product 实体，里面只有 categoryId，没有分类名。
 * 页面只能自己再拿分类列表去对照。这一步把分类名一并返回，前端不必再拼。
 * 不返回 deleted：能查到的商品都是未删除的，把内部删除标记带回前端没有必要。
 */
@Data
@Schema(description = "商品信息，含分类名")
public class ProductView {

    /**
     * 商品主键。
     */
    @Schema(description = "商品主键", example = "1")
    private Long id;

    /**
     * 所属分类 id。修改商品时，表单仍用这个值回填下拉框。
     */
    @Schema(description = "所属分类 id", example = "3")
    private Long categoryId;

    /**
     * 所属分类名。给人看。分类已删除时给一句说明，避免页面空白。
     */
    @Schema(description = "所属分类名", example = "数码电器")
    private String categoryName;

    /**
     * 商品名。
     */
    @Schema(description = "商品名", example = "无线鼠标")
    private String name;

    /**
     * 价格。
     */
    @Schema(description = "价格", example = "99.00")
    private BigDecimal price;

    /**
     * 库存。
     */
    @Schema(description = "库存", example = "10")
    private Integer stock;

    /**
     * 上下架状态：1 上架，0 下架。
     */
    @Schema(description = "状态：1 上架，0 下架", example = "1")
    private Integer status;

    /**
     * 创建时间。
     */
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    /**
     * 更新时间。
     */
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;
}
