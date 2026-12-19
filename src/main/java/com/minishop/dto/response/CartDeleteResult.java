package com.minishop.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 从购物车删除一件商品后的返回对象。
 * <p>
 * 字段风格和商品删除接口保持一致：productId、message。
 * 统一返回体里，这个对象放在 data 中。
 */
@Data
@Schema(description = "购物车删除结果")
public class CartDeleteResult {

    /**
     * 被拿掉的商品 id。
     */
    @Schema(description = "被拿掉的商品 id", example = "1")
    private Long productId;

    /**
     * 给人看的成功说明。
     */
    @Schema(description = "成功说明", example = "已从购物车删除")
    private String message;
}
