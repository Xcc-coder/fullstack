package com.minishop.controller;

import com.minishop.config.AuthInterceptor;
import com.minishop.dto.response.ApiErrorResult;
import com.minishop.dto.response.ApiResult;
import com.minishop.dto.response.AuthMeResult;
import com.minishop.dto.request.LoginRequest;
import com.minishop.dto.response.LoginResult;
import com.minishop.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 登录接口。
 * <p>
 * 查询用 GET，提交用 POST。
 * POST /api/auth/login 不需要 token。
 * GET /api/auth/me、POST /api/auth/logout 需要 token。
 * 退出成功后，当前 token 的 jti 会进入 Redis 黑名单，再用这张 token 访问业务接口会 401。
 * 成功和失败都走统一返回体。
 */
@RestController
@Tag(name = "登录", description = "登录、当前用户和退出。登录、退出提交 POST，当前用户查询 GET。")
@RequestMapping("/api/auth")
public class AuthController {

    /**
     * 登录业务。
     */
    @Resource
    private AuthService authService;

    /**
     * 登录。
     * POST /api/auth/login
     * Body：{"username":"admin","password":"..."}
     *
     * @param request 登录名和密码
     * @return 统一返回体，data 里有 token、username、roles、permissions
     */
    @SecurityRequirements
    @Operation(summary = "登录", description = "提交 username 和 password。成功 code=200，data 含 token、username、roles、permissions。用户名或密码为空返回 400；校验失败返回 401，message 为「用户名或密码错误」。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "登录成功", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "400", description = "用户名或密码为空", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "401", description = "用户名或密码错误", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @PostMapping("/login")
    public ApiResult<LoginResult> login(@Valid @RequestBody LoginRequest request) {
        return ApiResult.ok("登录成功", authService.login(request));
    }

    /**
     * 当前登录用户。
     * GET /api/auth/me
     * 请求头需要 Authorization: Bearer token
     *
     * @param request 用来读取拦截器放入的用户名
     * @return 统一返回体，data 含 username、roles、permissions
     */
    @Operation(summary = "当前用户", description = "需要登录。成功时 data 含 username、roles、permissions。未登录返回 401。刷新页面后前端用这个接口恢复角色和权限。")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "已登录", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @GetMapping("/me")
    public ApiResult<AuthMeResult> me(HttpServletRequest request) {
        String username = (String) request.getAttribute(AuthInterceptor.ATTR_USERNAME);
        return ApiResult.ok(authService.me(username));
    }

    /**
     * 退出登录。
     * POST /api/auth/logout
     * 没有请求体。当前 token 从 Authorization 头读取，拦截器已经校验过。
     *
     * @param request 用来读取拦截器放入的 token
     * @return 统一返回体
     */
    @Operation(summary = "退出登录", description = "需要登录。成功后当前 token 进入 Redis 黑名单，再用这张 token 访问需登录接口会 401。未登录 401。Redis 不可用时 500。")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "退出成功", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "500", description = "Redis 不可用，退出没有完成", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @PostMapping("/logout")
    public ApiResult<Void> logout(HttpServletRequest request) {
        String token = (String) request.getAttribute(AuthInterceptor.ATTR_TOKEN);
        authService.logout(token);
        return ApiResult.ok("已退出登录", null);
    }
}
