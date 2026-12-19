package com.minishop.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 新增用户时，前端传来的 JSON 请求体。
 * <p>
 * password 是明文，只在这一次请求里出现。Service 会先做 BCrypt，再写入 user.password。
 * roleIds 是要挂上的角色主键。可以传空数组，表示先建账号、暂不给角色。
 * 示例：{"username":"ops","password":"ops123","roleIds":[1]}
 */
@Data
@Schema(description = "新增用户请求")
public class UserCreateRequest {

    /**
     * 登录名。表字段 VARCHAR(50)，未删除和已删除账号共用这一列的唯一约束。
     */
    @Schema(description = "登录名，不能为空，最长 50 个字符", example = "ops", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "用户名不能为空")
    @Size(max = 50, message = "用户名最长 50 个字符")
    private String username;

    /**
     * 登录密码明文。最短 6 位，避免随手填一个过短的密码。
     */
    @Schema(description = "登录密码明文，长度 6 到 50", example = "ops123", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 50, message = "密码长度须在 6 到 50 个字符之间")
    private String password;

    /**
     * 要分配的角色 id 列表。
     * 不传时按空列表处理。传了重复 id 时，Service 会去重。
     */
    @Schema(description = "角色主键列表，可为空数组")
    @NotNull(message = "角色列表不能为 null，没有角色时请传 []")
    private List<Long> roleIds = new ArrayList<>();
}
