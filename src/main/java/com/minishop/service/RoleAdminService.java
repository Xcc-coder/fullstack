package com.minishop.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.minishop.dto.request.RoleCreateRequest;
import com.minishop.dto.request.RoleUpdateRequest;
import com.minishop.dto.response.PermissionOptionView;
import com.minishop.dto.response.RoleOptionView;
import com.minishop.dto.response.RoleViewDetail;
import com.minishop.entity.Permission;
import com.minishop.entity.Role;
import com.minishop.entity.RolePermission;
import com.minishop.exception.BadRequestException;
import com.minishop.exception.RoleNotFoundException;
import com.minishop.mapper.PermissionMapper;
import com.minishop.mapper.RoleMapper;
import com.minishop.mapper.RolePermissionMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 角色管理业务。
 * <p>
 * 角色是 RBAC 的中间层：用户挂角色，角色挂权限。
 * 改一个角色的权限后，所有挂着这个角色的用户，下一次请求就会按新权限被拦截。
 * 权限不写进 JWT，所以不必等 token 过期。前端按钮要等重新请求 /api/auth/me 才会更新。
 * <p>
 * 写角色和写 role_permission 放在同一个事务里。中途失败会回滚，不会出现「角色建好了但权限只写了一半」。
 */
@Service
public class RoleAdminService {

    /**
     * 种子数据里的内置角色。删除它们会让现有测试账号失去对照，所以禁止删除。
     * 名字和权限仍然可以改，方便你观察「改完角色权限后，viewer 的按钮会怎样变」。
     */
    public static final String BUILTIN_ADMIN = "ADMIN";
    public static final String BUILTIN_VIEWER = "VIEWER";

    /**
     * 角色表。
     */
    @Resource
    private RoleMapper roleMapper;

    /**
     * 权限表。保存角色前要确认 permissionIds 都存在；详情里也要列出当前权限。
     */
    @Resource
    private PermissionMapper permissionMapper;

    /**
     * 角色和权限的中间表。改权限时先删旧关联，再写入新关联。
     */
    @Resource
    private RolePermissionMapper rolePermissionMapper;

    /**
     * 把 Permission 实体转成带 id 的视图。角色详情和权限列表共用这一份转换。
     */
    @Resource
    private PermissionAdminService permissionAdminService;

    /**
     * 列出未删除角色，并带上各自的权限。
     * 对应 GET /api/roles/list。管理页左侧列表和修改表单都用这份数据。
     *
     * @return 角色列表；没有数据时返回空列表
     */
    public List<RoleViewDetail> listActive() {
        LambdaQueryWrapper<Role> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Role::getDeleted, 0);
        wrapper.orderByAsc(Role::getId);
        List<Role> roles = roleMapper.selectList(wrapper);
        List<RoleViewDetail> views = new ArrayList<>();
        if (roles == null) {
            return views;
        }
        for (Role role : roles) {
            views.add(toDetail(role));
        }
        return views;
    }

    /**
     * 给用户表单用的角色下拉选项。只带 id、code、name。
     * 用户管理页勾选角色时不需要把每个角色的权限列表也带回去，所以单独做一份更瘦的结果。
     *
     * @return 未删除角色摘要
     */
    public List<RoleOptionView> listOptions() {
        LambdaQueryWrapper<Role> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Role::getDeleted, 0);
        wrapper.orderByAsc(Role::getId);
        List<Role> roles = roleMapper.selectList(wrapper);
        List<RoleOptionView> views = new ArrayList<>();
        if (roles == null) {
            return views;
        }
        for (Role role : roles) {
            views.add(toOption(role));
        }
        return views;
    }

    /**
     * 按 id 查询一条未删除角色。
     *
     * @param id 角色主键
     * @return 角色详情
     */
    public RoleViewDetail getActiveById(Long id) {
        return toDetail(requireActive(id));
    }

    /**
     * 新增角色，并写入权限关联。
     * <p>
     * 步骤：检查编码是否已被占用 → 检查权限 id 都存在 → 插入 role → 写入 role_permission → 再查一次详情。
     * 编码创建后不再修改，避免文档、口头约定和库里的 ADMIN、VIEWER 对不上。
     *
     * @param request 已通过校验的请求体
     * @return 新建后的角色详情
     */
    @Transactional(rollbackFor = Exception.class)
    public RoleViewDetail create(RoleCreateRequest request) {
        String code = request.getCode().trim();
        String name = request.getName().trim();
        // 唯一约束包含已删除行。这里先查一次，给出明确中文，而不是等数据库抛重复键。
        if (roleMapper.findIdByCodeIgnoreDeleted(code) != null) {
            throw new BadRequestException("角色编码已存在：" + code);
        }
        List<Long> permissionIds = normalizeIds(request.getPermissionIds());
        requirePermissionsExist(permissionIds);

        Role role = new Role();
        role.setCode(code);
        role.setName(name);
        role.setDeleted(0);
        roleMapper.insert(role);

        replacePermissions(role.getId(), permissionIds);
        return getActiveById(role.getId());
    }

    /**
     * 修改角色名和权限。编码不改。
     * permissionIds 是修改后的完整集合，不是在旧权限上追加。
     *
     * @param request 已通过校验的请求体
     * @return 更新后的角色详情
     */
    @Transactional(rollbackFor = Exception.class)
    public RoleViewDetail update(RoleUpdateRequest request) {
        Role existing = requireActive(request.getId());
        List<Long> permissionIds = normalizeIds(request.getPermissionIds());
        requirePermissionsExist(permissionIds);

        // 只改 name。不要 setCode，避免把已经约定好的角色编码改掉。
        Role toUpdate = new Role();
        toUpdate.setId(existing.getId());
        toUpdate.setName(request.getName().trim());
        int rows = roleMapper.updateById(toUpdate);
        if (rows == 0) {
            throw new RoleNotFoundException(existing.getId());
        }

        replacePermissions(existing.getId(), permissionIds);
        return getActiveById(existing.getId());
    }

    /**
     * 软删除角色。
     * 内置 ADMIN、VIEWER 不能删。
     * 仍有未删除用户挂着这个角色时也不能删，需要先把那些用户改到别的角色。
     *
     * @param id 角色主键
     * @return 被删除的角色 id
     */
    @Transactional(rollbackFor = Exception.class)
    public Long delete(Long id) {
        Role existing = requireActive(id);
        if (BUILTIN_ADMIN.equals(existing.getCode()) || BUILTIN_VIEWER.equals(existing.getCode())) {
            throw new BadRequestException("内置角色不能删除：" + existing.getCode());
        }
        // 如果直接删掉仍在使用的角色，那些用户会突然失去一组权限，页面上也很难解释发生了什么。
        if (roleMapper.countActiveUsers(id) > 0) {
            throw new BadRequestException("仍有用户属于该角色，请先调整这些用户的角色");
        }
        int rows = roleMapper.deleteById(id);
        if (rows == 0) {
            throw new RoleNotFoundException(id);
        }
        // 角色已经软删除。关联表没有逻辑删除，把权限关联清掉，避免以后误连到已删角色。
        rolePermissionMapper.deleteByRoleId(id);
        return id;
    }

    /**
     * 确认这些角色 id 都存在且未删除。给用户分配角色时调用。
     * 这里用 400 而不是 404：当前操作的主体是用户，roleIds 只是请求体里的数据，填错了属于提交内容不合法。
     *
     * @param roleIds 已经去重的角色 id
     */
    public void requireRolesExist(List<Long> roleIds) {
        for (Long roleId : roleIds) {
            if (roleId == null) {
                throw new BadRequestException("角色 id 不能为空");
            }
            Role role = roleMapper.selectById(roleId);
            if (role == null) {
                throw new BadRequestException("角色不存在或已删除，id=" + roleId);
            }
        }
    }

    /**
     * 把实体转成带 id 的摘要。
     *
     * @param role 未删除角色
     * @return 角色摘要
     */
    public RoleOptionView toOption(Role role) {
        RoleOptionView view = new RoleOptionView();
        view.setId(role.getId());
        view.setCode(role.getCode());
        view.setName(role.getName());
        return view;
    }

    /**
     * 按 id 取出未删除角色。没有这条记录时抛 404 异常。
     *
     * @param id 角色主键
     * @return 未删除角色
     */
    private Role requireActive(Long id) {
        if (id == null) {
            throw new RoleNotFoundException(id);
        }
        Role role = roleMapper.selectById(id);
        if (role == null) {
            throw new RoleNotFoundException(id);
        }
        return role;
    }

    /**
     * 把角色实体转成管理端详情，并带上当前权限。
     *
     * @param role 未删除角色
     * @return 角色详情
     */
    private RoleViewDetail toDetail(Role role) {
        RoleViewDetail view = new RoleViewDetail();
        view.setId(role.getId());
        view.setCode(role.getCode());
        view.setName(role.getName());
        view.setCreatedAt(role.getCreatedAt());
        view.setUpdatedAt(role.getUpdatedAt());
        List<Permission> permissions = permissionMapper.listByRoleId(role.getId());
        List<PermissionOptionView> permissionViews = new ArrayList<>();
        if (permissions != null) {
            for (Permission permission : permissions) {
                permissionViews.add(permissionAdminService.toView(permission));
            }
        }
        view.setPermissions(permissionViews);
        return view;
    }

    /**
     * 去掉 null 和重复 id，保持原来的先后顺序。
     * 前端如果把同一个角色勾了两次，这里收成一次，避免插入 user_role 时撞上唯一约束。
     *
     * @param raw 请求里的 id 列表
     * @return 干净的 id 列表
     */
    static List<Long> normalizeIds(List<Long> raw) {
        // LinkedHashSet：既能去重，又能记住第一次出现的顺序。
        Set<Long> unique = new LinkedHashSet<>();
        if (raw != null) {
            for (Long id : raw) {
                if (id == null) {
                    throw new BadRequestException("id 列表里不能包含空值");
                }
                unique.add(id);
            }
        }
        return new ArrayList<>(unique);
    }

    /**
     * 确认这些权限 id 都存在且未删除。给角色分配权限时调用。
     *
     * @param permissionIds 已经去重的权限 id
     */
    private void requirePermissionsExist(List<Long> permissionIds) {
        for (Long permissionId : permissionIds) {
            Permission permission = permissionMapper.selectById(permissionId);
            if (permission == null) {
                throw new BadRequestException("权限不存在或已删除，id=" + permissionId);
            }
        }
    }

    /**
     * 用提交上来的完整权限集合替换旧关联。
     * 先删后插，语义是「改完之后这个角色拥有这些权限」，不是在旧权限上追加。
     *
     * @param roleId         角色主键
     * @param permissionIds  新的权限 id
     */
    private void replacePermissions(Long roleId, List<Long> permissionIds) {
        rolePermissionMapper.deleteByRoleId(roleId);
        for (Long permissionId : permissionIds) {
            RolePermission link = new RolePermission();
            link.setRoleId(roleId);
            link.setPermissionId(permissionId);
            rolePermissionMapper.insert(link);
        }
    }
}
