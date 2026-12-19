package com.minishop.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 修改用户时，前端传来的 JSON 请求体。
 * <p>
 * 路径是 POST /api/users/update。id、username、roleIds 都放在请求体里。
 * password 可以不传或传空字符串：表示这次不改密码。
 * 如果传了新密码，长度仍须在 6 到 50 之间。
 * 示例：{"id":3,"username":"ops","password":"","roleIds":[2]}
 */
@Data
@Schema(description = "修改用户请求")
public class UserUpdateRequest {

    /**
     * 要修改的用户 id。
     */
    @Schema(description = "要修改的用户 id", example = "3", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "用户 id 不能为空")
    private Long id;

    /**
     * 新的登录名。
     */
    @Schema(description = "新的登录名", example = "ops", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "用户名不能为空")
    @Size(max = 50, message = "用户名最长 50 个字符")
    private String username;

    /**
     * 新密码明文。空表示不修改。
     * 这里不加 @NotBlank，因为「不改密码」是合法请求。
     * 真正有内容时，Service 再检查长度。
     */
    @Schema(description = "新密码明文。不改密码时传空或不传", example = "")
    @Size(max = 50, message = "密码最长 50 个字符")
    private String password;

    /**
     * 修改后的角色 id 列表。提交的是完整结果，不是「再追加一个角色」。
     * Service 会先清掉旧的 user_role，再写入这一批。
     */
    @Schema(description = "角色主键列表，表示修改后的完整角色集合")
    @NotNull(message = "角色列表不能为 null，没有角色时请传 []")
    private List<Long> roleIds = new ArrayList<>();
}
