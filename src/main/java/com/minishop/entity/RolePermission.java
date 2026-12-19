package com.minishop.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 角色和权限的关联，对应表 role_permission。
 * <p>
 * 管理员角色会挂上分类、商品、用户、角色的管理权限。
 * 只读角色只挂列表和详情。没有这张表，拦截器就无从判断当前用户能不能删分类。
 * 管理端修改角色权限时，会先删旧关联，再写入新的 permission_id。
 */
@Data
@TableName("role_permission")
public class RolePermission {

    /**
     * 主键。对应表字段 id。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 角色 id。对应 role.id。
     */
    private Long roleId;

    /**
     * 权限 id。对应 permission.id。
     */
    private Long permissionId;
}
