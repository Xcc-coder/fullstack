package com.minishop.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 加入购物车时，前端传来的 JSON 请求体。
 * <p>
 * 购物车按「当前登录用户」存放，请求体里不要传 userId。
 * 用户 id 由登录拦截器从 token 解析后放进请求，Controller 再交给 Service。
 * <p>
 * 示例 JSON：{"productId":1,"quantity":2}
 * 如果购物车里已经有这件商品，Service 会把数量累加，而不是再新增一行。
 */
@Data
@Schema(description = "加入购物车请求")
public class CartAddRequest {

    /**
     * 要加入的商品 id。必须对应一条未删除、已上架的商品。
     */
    @Schema(description = "商品 id", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "商品 id 不能为空")
    private Long productId;

    /**
     * 本次要增加的数量。至少为 1。
     * 累加后的总数量不能超过当前库存，这条规则由 Service 再检查一次。
     */
    @Schema(description = "本次增加的数量，至少为 1", example = "2", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "数量至少为 1")
    private Integer quantity;
}
