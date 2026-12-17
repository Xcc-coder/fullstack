package com.minishop.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 用户和角色的关联，对应表 user_role。
 * <p>
 * 这张表只记「谁属于哪个角色」。没有 deleted 字段：
 * 解除关系时可以直接删这一行。当前学习阶段没有提供改角色的接口，种子数据写好即可。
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
