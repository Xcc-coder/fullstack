package com.minishop.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 修改商品时，前端传来的 JSON 请求体。
 * <p>
 * 约定：提交用 POST，不用 PUT。id 放在请求体里。
 * 字段校验和新增相同：name 非空最长 100，price >= 0，stock >= 0，status 只能 0 或 1。
 * 修改时这些字段都要传，因为表单会带出当前值再保存。
 * <p>
 * 示例 JSON：
 * {"id":1,"categoryId":3,"name":"无线鼠标","price":89.00,"stock":8,"status":1}
 */
@Data
@Schema(description = "修改商品请求")
public class ProductUpdateRequest {

    /**
     * 要修改的商品 id。不存在或已软删时，业务层返回 404。
     */
    @Schema(description = "要修改的商品 id", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "商品 id 不能为空")
    private Long id;

    /**
     * 所属分类 id。必须对应一条未删除分类。
     */
    @Schema(description = "所属分类 id，必须是未删除分类", example = "3", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "分类 id 不能为空")
    private Long categoryId;

    /**
     * 商品名。不能为空，最长 100。
     */
    @Schema(description = "商品名，不能为空，最长 100 个字符", example = "无线鼠标", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "商品名不能为空")
    @Size(max = 100, message = "商品名最长 100 个字符")
    private String name;

    /**
     * 价格。必须 >= 0。
     */
    @Schema(description = "价格，必须大于等于 0", example = "89.00", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "价格不能为空")
    @DecimalMin(value = "0", message = "价格不能小于 0")
    @Digits(integer = 8, fraction = 2, message = "价格最多 8 位整数和 2 位小数")
    private BigDecimal price;

    /**
     * 库存。必须 >= 0。
     */
    @Schema(description = "库存，必须大于等于 0", example = "8", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "库存不能为空")
    @Min(value = 0, message = "库存不能小于 0")
    private Integer stock;

    /**
     * 上下架。只能是 0 或 1。
     */
    @Schema(description = "状态：1 上架，0 下架", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态只能是 0 或 1")
    @Max(value = 1, message = "状态只能是 0 或 1")
    private Integer status;
}
