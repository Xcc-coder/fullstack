package com.minishop.controller;

import com.minishop.annotation.RequirePermission;
import com.minishop.config.AuthInterceptor;
import com.minishop.dto.request.UserCreateRequest;
import com.minishop.dto.request.UserDeleteRequest;
import com.minishop.dto.request.UserUpdateRequest;
import com.minishop.dto.response.ApiErrorResult;
import com.minishop.dto.response.ApiResult;
import com.minishop.dto.response.RoleOptionView;
import com.minishop.dto.response.UserDeleteResult;
import com.minishop.dto.response.UserView;
import com.minishop.service.RoleAdminService;
import com.minishop.service.UserAdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 用户管理接口。
 * <p>
 * 查询用 GET，提交用 POST。返回用户信息时不带密码。
 * 这些接口都要先登录，再按权限拦截。viewer 没有 user:*，调用会得到 403。
 * <p>
 * 当前接口：
 * <ul>
 *   <li>GET /api/users/list</li>
 *   <li>GET /api/users/get?id=</li>
 *   <li>GET /api/users/role-options</li>
 *   <li>POST /api/users/create</li>
 *   <li>POST /api/users/update</li>
 *   <li>POST /api/users/delete</li>
 * </ul>
 */
@RestController
@Tag(name = "用户管理", description = "用户列表、详情、新增、修改、删除。查询 GET，提交 POST。返回结果不含密码。")
@RequestMapping("/api/users")
public class UserAdminController {

    /**
     * 用户管理业务。Controller 只负责接请求、调 Service、把结果包进统一返回体。
     */
    @Resource
    private UserAdminService userAdminService;

    /**
     * 角色管理业务。用户表单需要一份可勾选的角色列表。
     */
    @Resource
    private RoleAdminService roleAdminService;

    /**
     * 查询未删除用户列表。
     *
     * @return 统一返回体，data 为用户数组
     */
    @Operation(summary = "用户列表", description = "需要登录，且需要权限 user:list。成功时 data 为未删除用户数组，含角色，不含密码。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为用户数组", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "403", description = "没有权限执行此操作", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @RequirePermission("user:list")
    @GetMapping("/list")
    public ApiResult<List<UserView>> list() {
        // 没有用户时返回空数组，不要返回 null。前端按数组渲染列表。
        return ApiResult.ok(userAdminService.listActive());
    }

    /**
     * 按 id 查询一条用户。
     *
     * @param id 用户 id
     * @return 统一返回体，data 为用户
     */
    @Operation(summary = "用户详情", description = "需要登录，且需要权限 user:get。成功时 data 为用户对象，不含密码。不存在或已删除时 404。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为用户", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "400", description = "缺少 id，或 id 不是数字", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "403", description = "没有权限执行此操作", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "404", description = "用户不存在或已删除", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @RequirePermission("user:get")
    @GetMapping("/get")
    public ApiResult<UserView> get(
            @Parameter(description = "用户 id", required = true, example = "1")
            @RequestParam("id") Long id) {
        return ApiResult.ok(userAdminService.getActiveById(id));
    }

    /**
     * 给用户表单准备的角色选项。
     * 单独放在用户接口下，是为了：只有用户管理权限、没有角色管理权限时，仍能给用户勾选角色。
     *
     * @return 统一返回体，data 为角色摘要数组
     */
    @Operation(summary = "用户可选角色", description = "需要登录，且需要权限 user:list。成功时 data 为未删除角色的 id、code、name。")
    @RequirePermission("user:list")
    @GetMapping("/role-options")
    public ApiResult<List<RoleOptionView>> roleOptions() {
        return ApiResult.ok(roleAdminService.listOptions());
    }

    /**
     * 新增用户。
     *
     * @param request 用户名、明文密码、角色 id 列表
     * @return 统一返回体，data 为新建用户
     */
    @Operation(summary = "新增用户", description = "需要登录，且需要权限 user:create。密码会先做 BCrypt 再入库。用户名重复返回 400。成功时 data 不含密码。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为新建用户", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "400", description = "字段不合法、用户名已存在，或角色 id 无效", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "403", description = "没有权限执行此操作", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @RequirePermission("user:create")
    @PostMapping("/create")
    public ApiResult<UserView> create(@Valid @RequestBody UserCreateRequest request) {
        return ApiResult.ok("用户已创建", userAdminService.create(request));
    }

    /**
     * 修改用户。
     *
     * @param request 用户 id、登录名、可选新密码、角色 id 列表
     * @return 统一返回体，data 为更新后的用户
     */
    @Operation(summary = "修改用户", description = "需要登录，且需要权限 user:update。password 为空表示不改密码。roleIds 是修改后的完整角色集合。不能去掉最后一个管理员。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为更新后的用户", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "400", description = "字段不合法，或会去掉最后一个管理员", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "403", description = "没有权限执行此操作", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "404", description = "用户不存在或已删除", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @RequirePermission("user:update")
    @PostMapping("/update")
    public ApiResult<UserView> update(@Valid @RequestBody UserUpdateRequest request) {
        return ApiResult.ok("用户已更新", userAdminService.update(request));
    }

    /**
     * 软删除用户。
     *
     * @param request        用户 id
     * @param servletRequest 用来读取当前登录用户 id
     * @return 统一返回体，message 为「用户已删除」
     */
    @Operation(summary = "删除用户", description = "需要登录，且需要权限 user:delete。不能删除当前登录账号，也不能删除最后一个管理员。成功后该账号不能再登录。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为删除结果", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "400", description = "id 为空，或违反删除规则", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "403", description = "没有权限执行此操作", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "404", description = "用户不存在或已删除", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @RequirePermission("user:delete")
    @PostMapping("/delete")
    public ApiResult<UserDeleteResult> delete(@Valid @RequestBody UserDeleteRequest request,
                                              HttpServletRequest servletRequest) {
        // 当前登录用户 id 由登录拦截器放进请求属性。删除时用它判断「是不是在删自己」。
        Long operatorUserId = parseUserId(servletRequest.getAttribute(AuthInterceptor.ATTR_USER_ID));
        Long deletedId = userAdminService.delete(request.getId(), operatorUserId);
        UserDeleteResult body = new UserDeleteResult();
        body.setId(deletedId);
        body.setMessage("用户已删除");
        // 外层 message 也写成给人看的成功说明，页面可以直接显示。
        return ApiResult.ok(body.getMessage(), body);
    }

    /**
     * 把拦截器放入的用户 id 转成 Long。
     *
     * @param raw JWT subject
     * @return 用户 id；格式不对时返回 null
     */
    private Long parseUserId(Object raw) {
        if (raw == null) {
            return null;
        }
        try {
            // 拦截器放进去的是字符串形式的用户 id，这里转回 Long 再和被删用户比较。
            return Long.valueOf(String.valueOf(raw));
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
