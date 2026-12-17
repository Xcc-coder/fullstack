package com.minishop.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * GET /api/auth/me 成功时放在 data 里的对象。
 * 只返回当前用户名，方便前端刷新后恢复顶栏显示。
 */
@Data
@Schema(description = "当前登录用户")
public class AuthMeResult {

    /**
     * 当前登录名。
     */
    @Schema(description = "当前登录名", example = "admin")
    private String username;
}
