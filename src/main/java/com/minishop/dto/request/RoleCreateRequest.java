package com.minishop.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 新增角色时，前端传来的 JSON 请求体。
 * <p>
 * code 给程序判断，创建后不再改。约定用大写字母开头，后面可以跟大写字母、数字、下划线。
 * permissionIds 是这个角色一开始拥有的权限主键。
 * 示例：{"code":"OPS","name":"运营","permissionIds":[1,2]}
 */
@Data
@Schema(description = "新增角色请求")
public class RoleCreateRequest {

    /**
     * 角色编码。和表字段 VARCHAR(50)、唯一约束对齐。
     */
    @Schema(description = "角色编码，大写字母开头，最长 50", example = "OPS", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "角色编码不能为空")
    @Size(max = 50, message = "角色编码最长 50 个字符")
    @Pattern(regexp = "^[A-Z][A-Z0-9_]*$", message = "角色编码须以大写字母开头，只能包含大写字母、数字和下划线")
    private String code;

    /**
     * 角色显示名。
     */
    @Schema(description = "角色名，不能为空，最长 50 个字符", example = "运营", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "角色名不能为空")
    @Size(max = 50, message = "角色名最长 50 个字符")
    private String name;

    /**
     * 要挂上的权限 id 列表。没有权限时传 []。
     */
    @Schema(description = "权限主键列表，可为空数组")
    @NotNull(message = "权限列表不能为 null，没有权限时请传 []")
    private List<Long> permissionIds = new ArrayList<>();
}
