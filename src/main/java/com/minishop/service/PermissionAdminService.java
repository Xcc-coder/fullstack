package com.minishop.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.minishop.dto.response.PermissionOptionView;
import com.minishop.entity.Permission;
import com.minishop.mapper.PermissionMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 权限点的只读查询。
 * <p>
 * 这一步不提供「新增一种权限编码」的接口。
 * 权限编码必须和 Controller 上的 @RequirePermission 对得上。
 * 如果页面能随便造一个 order:export，库里有这行，后端却没有对应注解，看起来像配了权限，实际没有接口会认它。
 * 所以权限点继续由 SQL 种子维护。管理端只列出未删除权限，供角色勾选。
 */
@Service
public class PermissionAdminService {

    /**
     * 权限 Mapper。
     */
    @Resource
    private PermissionMapper permissionMapper;

    /**
     * 列出全部未删除权限，按 id 升序。
     *
     * @return 权限点列表；没有数据时返回空列表
     */
    public List<PermissionOptionView> listActive() {
        // 角色管理页要按主键勾选权限，所以这里必须把 id 一起返回。
        // /api/auth/me 里的 PermissionView 只有 code、name，不够给管理表单用。
        LambdaQueryWrapper<Permission> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Permission::getDeleted, 0);
        wrapper.orderByAsc(Permission::getId);
        List<Permission> permissions = permissionMapper.selectList(wrapper);
        List<PermissionOptionView> views = new ArrayList<>();
        if (permissions == null) {
            return views;
        }
        for (Permission permission : permissions) {
            views.add(toView(permission));
        }
        return views;
    }

    /**
     * 把实体转成管理端视图。只带 id、code、name。
     *
     * @param permission 未删除权限
     * @return 给前端的权限点
     */
    public PermissionOptionView toView(Permission permission) {
        PermissionOptionView view = new PermissionOptionView();
        view.setId(permission.getId());
        view.setCode(permission.getCode());
        view.setName(permission.getName());
        return view;
    }
}
