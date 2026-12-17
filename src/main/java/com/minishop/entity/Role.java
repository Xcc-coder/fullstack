package com.minishop.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 角色实体，对应数据库表 role。
 * <p>
 * 用户通过 user_role 挂到角色上。程序判断身份时优先看 code，例如 ADMIN、VIEWER。
 * name 给人看，会出现在 /api/auth/me 和前端调试页。
 * role 在部分 SQL 语境里容易和关键字混淆，所以 @TableName 带上反引号。
 */
@Data
@Schema(description = "角色")
@TableName("`role`")
public class Role {

    /**
     * 主键。对应表字段 id。
     */
    @Schema(description = "角色主键", example = "1")
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 角色编码。对应表字段 code，唯一。
     */
    @Schema(description = "角色编码", example = "ADMIN")
    private String code;

    /**
     * 角色显示名。对应表字段 name。
     */
    @Schema(description = "角色名", example = "管理员")
    private String name;

    /**
     * 创建时间。对应表字段 created_at。
     */
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    /**
     * 更新时间。对应表字段 updated_at。
     */
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;

    /**
     * 删除标记。对应表字段 deleted：0 正常，1 已删。
     * 已删除角色不再给用户带来权限。
     */
    @Schema(description = "删除标记：0 正常，1 已删", example = "0")
    @TableLogic
    private Integer deleted;
}
