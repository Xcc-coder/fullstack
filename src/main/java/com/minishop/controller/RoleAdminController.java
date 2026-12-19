package com.minishop.controller;

import com.minishop.annotation.RequirePermission;
import com.minishop.dto.request.RoleCreateRequest;
import com.minishop.dto.request.RoleDeleteRequest;
import com.minishop.dto.request.RoleUpdateRequest;
import com.minishop.dto.response.ApiErrorResult;
import com.minishop.dto.response.ApiResult;
import com.minishop.dto.response.RoleDeleteResult;
import com.minishop.dto.response.RoleViewDetail;
import com.minishop.service.RoleAdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 角色管理接口。
 * <p>
 * 查询用 GET，提交用 POST。
 * 修改角色权限后，挂着这个角色的用户下一次请求就会按新权限拦截。
 * 前端要重新拉 /api/auth/me，按钮才会跟着变。
 * <p>
 * 当前接口：
 * <ul>
 *   <li>GET /api/roles/list</li>
 *   <li>GET /api/roles/get?id=</li>
 *   <li>POST /api/roles/create</li>
 *   <li>POST /api/roles/update</li>
 *   <li>POST /api/roles/delete</li>
 * </ul>
 */
@RestController
@Tag(name = "角色管理", description = "角色列表、详情、新增、修改、删除。查询 GET，提交 POST。")
@RequestMapping("/api/roles")
public class RoleAdminController {

    /**
     * 角色管理业务。
     */
    @Resource
    private RoleAdminService roleAdminService;

    /**
     * 查询未删除角色列表。
     *
     * @return 统一返回体，data 为角色数组
     */
    @Operation(summary = "角色列表", description = "需要登录，且需要权限 role:list。成功时 data 为未删除角色数组，含当前权限。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为角色数组", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "403", description = "没有权限执行此操作", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @RequirePermission("role:list")
    @GetMapping("/list")
    public ApiResult<List<RoleViewDetail>> list() {
        return ApiResult.ok(roleAdminService.listActive());
    }

    /**
     * 按 id 查询一条角色。
     *
     * @param id 角色 id
     * @return 统一返回体，data 为角色详情
     */
    @Operation(summary = "角色详情", description = "需要登录，且需要权限 role:get。不存在或已删除时 404。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为角色", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "400", description = "缺少 id，或 id 不是数字", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "403", description = "没有权限执行此操作", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "404", description = "角色不存在或已删除", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @RequirePermission("role:get")
    @GetMapping("/get")
    public ApiResult<RoleViewDetail> get(
            @Parameter(description = "角色 id", required = true, example = "1")
            @RequestParam("id") Long id) {
        return ApiResult.ok(roleAdminService.getActiveById(id));
    }

    /**
     * 新增角色。
     *
     * @param request 编码、名称、权限 id 列表
     * @return 统一返回体，data 为新建角色
     */
    @Operation(summary = "新增角色", description = "需要登录，且需要权限 role:create。编码重复或权限 id 无效时返回 400。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为新建角色", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "400", description = "字段不合法、编码已存在，或权限 id 无效", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "403", description = "没有权限执行此操作", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @RequirePermission("role:create")
    @PostMapping("/create")
    public ApiResult<RoleViewDetail> create(@Valid @RequestBody RoleCreateRequest request) {
        return ApiResult.ok("角色已创建", roleAdminService.create(request));
    }

    /**
     * 修改角色名和权限。
     *
     * @param request 角色 id、名称、权限 id 列表
     * @return 统一返回体，data 为更新后的角色
     */
    @Operation(summary = "修改角色", description = "需要登录，且需要权限 role:update。编码不能改。permissionIds 是修改后的完整权限集合。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为更新后的角色", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "400", description = "字段不合法，或权限 id 无效", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "403", description = "没有权限执行此操作", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "404", description = "角色不存在或已删除", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @RequirePermission("role:update")
    @PostMapping("/update")
    public ApiResult<RoleViewDetail> update(@Valid @RequestBody RoleUpdateRequest request) {
        return ApiResult.ok("角色已更新", roleAdminService.update(request));
    }

    /**
     * 软删除角色。
     *
     * @param request 角色 id
     * @return 统一返回体，message 为「角色已删除」
     */
    @Operation(summary = "删除角色", description = "需要登录，且需要权限 role:delete。内置 ADMIN、VIEWER 不能删。仍有用户属于该角色时返回 400。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为删除结果", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "400", description = "id 为空，或违反删除规则", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "403", description = "没有权限执行此操作", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "404", description = "角色不存在或已删除", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @RequirePermission("role:delete")
    @PostMapping("/delete")
    public ApiResult<RoleDeleteResult> delete(@Valid @RequestBody RoleDeleteRequest request) {
        Long deletedId = roleAdminService.delete(request.getId());
        RoleDeleteResult body = new RoleDeleteResult();
        body.setId(deletedId);
        body.setMessage("角色已删除");
        // 删除成功后列表里不应再出现这个角色。前端收到后会重新拉列表。
        return ApiResult.ok(body.getMessage(), body);
    }
}
