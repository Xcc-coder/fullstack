package com.minishop.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 用户和角色的关联，对应表 user_role。
 * <p>
 * 这张表只记「谁属于哪个角色」。没有 deleted 字段：
 * 解除关系时可以直接删这一行。管理端修改用户角色时，会先删旧关联，再写入新的 role_id。
 */
@Data
@TableName("user_role")
public class UserRole {

    /**
     * 主键。对应表字段 id。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 用户 id。对应 user.id。
     */
    private Long userId;

    /**
     * 角色 id。对应 role.id。
     */
    private Long roleId;
}
