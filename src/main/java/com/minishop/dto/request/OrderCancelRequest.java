package com.minishop.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 取消订单时，前端传来的 JSON 请求体。
 * <p>
 * 约定：提交用 POST，不用 DELETE。路径写成 POST /api/orders/cancel。
 * 只能取消当前登录用户自己的、状态为待支付的订单。请求体里不要传 userId。
 * <p>
 * 示例 JSON：{"id":1}
 */
@Data
@Schema(description = "取消订单请求")
public class OrderCancelRequest {

    /**
     * 要取消的订单 id。
     */
    @Schema(description = "订单 id", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "订单 id 不能为空")
    private Long id;
}
