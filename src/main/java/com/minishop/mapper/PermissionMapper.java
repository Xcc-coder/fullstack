package com.minishop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.minishop.entity.Permission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 权限表 Mapper。
 * <p>
 * 一个用户的权限来自：user_role → role → role_permission → permission。
 * 拦截器和 /api/auth/me 都走这条链路。已删除角色、已删除权限都不算数。
 */
@Mapper
public interface PermissionMapper extends BaseMapper<Permission> {

    /**
     * 查出某个用户当前拥有的未删除权限。
     * DISTINCT 是为了：同一个用户如果以后挂了多个角色，相同权限只返回一次。
     *
     * @param userId 用户主键
     * @return 权限列表，按 id 升序；没有权限时返回空列表
     */
    @Select("""
            SELECT DISTINCT p.id, p.code, p.name, p.created_at, p.updated_at, p.deleted
            FROM `permission` p
            INNER JOIN role_permission rp ON rp.permission_id = p.id
            INNER JOIN `role` r ON r.id = rp.role_id AND r.deleted = 0
            INNER JOIN user_role ur ON ur.role_id = r.id
            WHERE ur.user_id = #{userId}
              AND p.deleted = 0
            ORDER BY p.id
            """)
    List<Permission> listByUserId(@Param("userId") Long userId);

    /**
     * 查出某个角色当前拥有的未删除权限。
     * 管理端打开角色详情、回填勾选框时走这里。
     *
     * @param roleId 角色主键
     * @return 权限列表，按 id 升序；没有权限时返回空列表
     * <p>
     * 手写 SQL 要自己过滤 p.deleted = 0。已删除权限即使还留在 role_permission 里，也不应再出现在角色详情中。
     */
    @Select("""
            SELECT p.id, p.code, p.name, p.created_at, p.updated_at, p.deleted
            FROM `permission` p
            INNER JOIN role_permission rp ON rp.permission_id = p.id
            WHERE rp.role_id = #{roleId}
              AND p.deleted = 0
            ORDER BY p.id
            """)
    List<Permission> listByRoleId(@Param("roleId") Long roleId);
}
