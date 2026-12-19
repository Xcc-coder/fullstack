package com.minishop.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 从购物车删除一件商品时，前端传来的 JSON 请求体。
 * <p>
 * 约定和商品删除一样：提交用 POST，不用 DELETE。
 * 这里删的是当前用户购物车里的这一件，不会改 product 表。
 * <p>
 * 示例 JSON：{"productId":1}
 */
@Data
@Schema(description = "删除购物车商品请求")
public class CartDeleteRequest {

    /**
     * 要从购物车拿掉的商品 id。
     */
    @Schema(description = "商品 id", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "商品 id 不能为空")
    private Long productId;
}
