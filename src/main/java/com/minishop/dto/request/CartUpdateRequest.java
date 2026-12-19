package com.minishop.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 修改购物车数量时，前端传来的 JSON 请求体。
 * <p>
 * 这里的 quantity 是改完之后的数量，不是在原数量上再加多少。
 * 例如原来是 2，想改成 5，就传 quantity=5。
 * <p>
 * 示例 JSON：{"productId":1,"quantity":5}
 */
@Data
@Schema(description = "修改购物车数量请求")
public class CartUpdateRequest {

    /**
     * 购物车里已有的商品 id。
     */
    @Schema(description = "商品 id", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "商品 id 不能为空")
    private Long productId;

    /**
     * 修改后的数量。至少为 1。想去掉这件商品请走删除接口，不要把数量改成 0。
     */
    @Schema(description = "修改后的数量，至少为 1", example = "5", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "数量至少为 1")
    private Integer quantity;
}
