package com.minishop.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 登录成功后放在统一返回体 data 里的对象。
 * <p>
 * token 给后续请求放进 Authorization 头。
 * username 给页面顶栏显示。
 * 不返回密码，也不返回用户 id 以外的敏感字段。这一步前端只需要 token 和 username。
 */
@Data
@Schema(description = "登录成功结果")
public class LoginResult {

    /**
     * JWT。前端保存后，访问分类、商品、/api/auth/me 时带上。
     */
    @Schema(description = "登录 token", example = "eyJhbGciOiJIUzI1NiJ9...")
    private String token;

    /**
     * 当前登录名。
     */
    @Schema(description = "登录名", example = "admin")
    private String username;
}
