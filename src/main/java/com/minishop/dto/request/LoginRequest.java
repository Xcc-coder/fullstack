package com.minishop.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 登录请求体。
 * <p>
 * 前端 POST /api/auth/login 时提交 username 和 password。
 * password 这里是用户输入的明文，只在这一次请求里出现。
 * 服务端拿它和库里的 BCrypt 哈希比对，不会把明文写入数据库，也不会写进日志。
 */
@Data
@Schema(description = "登录请求")
public class LoginRequest {

    /**
     * 登录名。不能为空。
     */
    @Schema(description = "登录名", example = "admin", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "用户名不能为空")
    @Size(max = 50, message = "用户名最长 50 个字符")
    private String username;

    /**
     * 登录密码明文。不能为空。
     */
    @Schema(description = "登录密码", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "密码不能为空")
    @Size(max = 50, message = "密码最长 50 个字符")
    private String password;
}
