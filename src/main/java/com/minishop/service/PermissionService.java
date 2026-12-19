package com.minishop.service;

import com.minishop.dto.response.PermissionView;
import com.minishop.dto.response.RoleView;
import com.minishop.entity.Permission;
import com.minishop.entity.Role;
import com.minishop.mapper.PermissionMapper;
import com.minishop.mapper.RoleMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 角色和权限查询。
 * <p>
 * 登录本身只确认「你是谁」。这一层再回答「你能做什么」。
 * 权限从用户 → 角色 → 权限点这条链路查出来，不把权限写进 JWT。
 * 这样改角色权限后，下一次请求就会按新结果拦截，不必等 token 过期。
 */
@Service
public class PermissionService {

    /**
     * 角色查询。
     */
    @Resource
    private RoleMapper roleMapper;

    /**
     * 权限查询。
     */
    @Resource
    private PermissionMapper permissionMapper;

    /**
     * 当前用户的角色列表。
     *
     * @param userId 用户主键
     * @return 角色视图，没有角色时返回空列表
     */
    public List<RoleView> listRoles(Long userId) {
        List<RoleView> views = new ArrayList<>();
        if (userId == null) {
            return views;
        }
        List<Role> roles = roleMapper.listByUserId(userId);
        if (roles == null) {
            return views;
        }
        for (Role role : roles) {
            RoleView view = new RoleView();
            view.setCode(role.getCode());
            view.setName(role.getName());
            views.add(view);
        }
        return views;
    }

    /**
     * 当前用户的权限列表。
     *
     * @param userId 用户主键
     * @return 权限视图，没有权限时返回空列表
     */
    public List<PermissionView> listPermissions(Long userId) {
        List<PermissionView> views = new ArrayList<>();
        if (userId == null) {
            return views;
        }
        List<Permission> permissions = permissionMapper.listByUserId(userId);
        if (permissions == null) {
            return views;
        }
        for (Permission permission : permissions) {
            PermissionView view = new PermissionView();
            view.setCode(permission.getCode());
            view.setName(permission.getName());
            views.add(view);
        }
        return views;
    }

    /**
     * 判断用户是否拥有指定权限编码。
     *
     * @param userId         用户主键
     * @param permissionCode 例如 category:delete
     * @return 有这个未删除权限时返回 true
     */
    public boolean hasPermission(Long userId, String permissionCode) {
        if (userId == null || permissionCode == null || permissionCode.isBlank()) {
            return false;
        }
        List<Permission> permissions = permissionMapper.listByUserId(userId);
        if (permissions == null) {
            return false;
        }
        for (Permission permission : permissions) {
            if (permissionCode.equals(permission.getCode())) {
                return true;
            }
        }
        return false;
    }
}
