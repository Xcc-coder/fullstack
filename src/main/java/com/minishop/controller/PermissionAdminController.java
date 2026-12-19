package com.minishop.controller;

import com.minishop.annotation.RequirePermission;
import com.minishop.dto.response.ApiErrorResult;
import com.minishop.dto.response.ApiResult;
import com.minishop.dto.response.PermissionOptionView;
import com.minishop.service.PermissionAdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 权限点只读接口。
 * <p>
 * 给角色管理页列出全部可勾选权限。
 * 这一步不提供新增、修改、删除权限编码的接口，避免页面造出后端并不认识的编码。
 */
@RestController
@Tag(name = "权限点", description = "列出全部未删除权限。查询 GET。")
@RequestMapping("/api/permissions")
public class PermissionAdminController {

    /**
     * 权限点只读查询。
     */
    @Resource
    private PermissionAdminService permissionAdminService;

    /**
     * 列出未删除权限。
     *
     * @return 统一返回体，data 为权限数组
     */
    @Operation(summary = "权限列表", description = "需要登录，且需要权限 permission:list。成功时 data 为未删除权限数组，含 id、code、name。")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "统一成功返回体，data 为权限数组", content = @Content(schema = @Schema(implementation = ApiResult.class))),
            @ApiResponse(responseCode = "401", description = "请先登录", content = @Content(schema = @Schema(implementation = ApiErrorResult.class))),
            @ApiResponse(responseCode = "403", description = "没有权限执行此操作", content = @Content(schema = @Schema(implementation = ApiErrorResult.class)))
    })
    @RequirePermission("permission:list")
    @GetMapping("/list")
    public ApiResult<List<PermissionOptionView>> list() {
        // 角色表单按这里返回的 id 提交 permissionIds。code 只用来给人看、给程序对照。
        return ApiResult.ok(permissionAdminService.listActive());
    }
}
