package com.minishop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.minishop.entity.RolePermission;
import org.apache.ibatis.annotations.Mapper;

/**
 * 角色权限关联表 Mapper。
 * <p>
 * 拦截器查用户权限时走 PermissionMapper 的联表查询，不直接扫这张表。
 * 保留这个 Mapper，是为了实体和表能对上。
 */
@Mapper
public interface RolePermissionMapper extends BaseMapper<RolePermission> {
}
