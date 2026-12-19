package com.minishop.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 修改角色时，前端传来的 JSON 请求体。
 * <p>
 * 可以改 name 和 permissionIds。code 创建后保持不变，所以请求体里不再收 code。
 * permissionIds 是修改后的完整权限集合。Service 会先清掉旧的 role_permission，再写入这一批。
 * 示例：{"id":3,"name":"运营专员","permissionIds":[1,2,6]}
 */
@Data
@Schema(description = "修改角色请求")
public class RoleUpdateRequest {

    /**
     * 要修改的角色 id。
     */
    @Schema(description = "要修改的角色 id", example = "3", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "角色 id 不能为空")
    private Long id;

    /**
     * 新的角色名。
     */
    @Schema(description = "新的角色名", example = "运营专员", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "角色名不能为空")
    @Size(max = 50, message = "角色名最长 50 个字符")
    private String name;

    /**
     * 修改后的权限 id 列表。
     */
    @Schema(description = "权限主键列表，表示修改后的完整权限集合")
    @NotNull(message = "权限列表不能为 null，没有权限时请传 []")
    private List<Long> permissionIds = new ArrayList<>();
}
