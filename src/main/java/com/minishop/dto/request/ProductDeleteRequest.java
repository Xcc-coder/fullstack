package com.minishop.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 删除商品时，前端传来的 JSON 请求体。
 * <p>
 * 约定：提交用 POST，不用 DELETE。路径写成 POST /api/products/delete，id 放在请求体里。
 * 真正执行时仍是把 deleted 从 0 改成 1，不是把行从数据库里拿掉。
 * <p>
 * 示例 JSON：{"id":1}
 */
@Data
@Schema(description = "删除商品请求")
public class ProductDeleteRequest {

    /**
     * 要删除的商品 id。
     * @NotNull：请求体里必须带 id，否则框架返回 400。
     */
    @Schema(description = "要删除的商品 id", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "商品 id 不能为空")
    private Long id;
}
