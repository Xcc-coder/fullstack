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
 * 新增商品时，前端传来的 JSON 请求体。
 * <p>
 * 不直接用 Product 实体接请求，是因为实体里有 id、时间、deleted，这些不该让调用方随便填。
 * <p>
 * 示例 JSON：
 * {"categoryId":3,"name":"无线鼠标","price":99.00,"stock":10,"status":1}
 * status 可以不传，Service 会默认成 1（上架）。
 * <p>
 * @Schema 只影响文档展示。真正的校验由下面的 jakarta 注解执行，失败时 HTTP 400。
 */
@Data
@Schema(description = "新增商品请求")
public class ProductCreateRequest {

    /**
     * 所属分类 id。必须对应一条未删除分类。
     * 分类是否存在由 Service 再查一次；这里只保证请求体里带了这个字段。
     */
    @Schema(description = "所属分类 id，必须是未删除分类", example = "3", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "分类 id 不能为空")
    private Long categoryId;

    /**
     * 商品名。不能为空，最长 100，和表字段 VARCHAR(100) 对齐。
     */
    @Schema(description = "商品名，不能为空，最长 100 个字符", example = "无线鼠标", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "商品名不能为空")
    @Size(max = 100, message = "商品名最长 100 个字符")
    private String name;

    /**
     * 价格。必须 >= 0。
     * @Digits 对齐 DECIMAL(10,2)：整数最多 8 位，小数最多 2 位。
     */
    @Schema(description = "价格，必须大于等于 0", example = "99.00", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "价格不能为空")
    @DecimalMin(value = "0", message = "价格不能小于 0")
    @Digits(integer = 8, fraction = 2, message = "价格最多 8 位整数和 2 位小数")
    private BigDecimal price;

    /**
     * 库存。可以不传，不传时 Service 默认 0。传了就必须 >= 0。
     */
    @Schema(description = "库存，必须大于等于 0；不传时默认 0", example = "10")
    @Min(value = 0, message = "库存不能小于 0")
    private Integer stock;

    /**
     * 上下架。可以不传，不传时 Service 默认 1。传了只能是 0 或 1。
     */
    @Schema(description = "状态：1 上架，0 下架；不传时默认 1", example = "1")
    @Min(value = 0, message = "状态只能是 0 或 1")
    @Max(value = 1, message = "状态只能是 0 或 1")
    private Integer status;
}
