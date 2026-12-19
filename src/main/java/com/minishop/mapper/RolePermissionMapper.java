package com.minishop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.minishop.entity.RolePermission;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 角色权限关联表 Mapper。
 * <p>
 * 拦截器查用户权限时走 PermissionMapper 的联表查询，不直接扫这张表。
 * 管理端改角色权限时，先按 role_id 删掉旧关联，再插入新的 permission_id。
 */
@Mapper
public interface RolePermissionMapper extends BaseMapper<RolePermission> {

    /**
     * 删除某个角色的全部权限关联。
     *
     * @param roleId 角色主键
     * @return 删掉的行数
     */
    @Delete("DELETE FROM role_permission WHERE role_id = #{roleId}")
    int deleteByRoleId(@Param("roleId") Long roleId);
}
