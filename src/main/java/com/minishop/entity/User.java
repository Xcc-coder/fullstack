package com.minishop.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 登录用户实体，对应数据库表 user。
 * <p>
 * user 在部分 MySQL 语境里容易和系统表混淆。建表脚本用了反引号，
 * 实体写成 @TableName("`user`")，让生成的 SQL 也带上反引号。
 * <p>
 * password 字段存的是 BCrypt 哈希，不是用户输入的明文。接口返回时不要把这个字段带回前端。
 * 角色不写在 user 表上，而是通过 user_role 关联。这个实体仍然只描述登录账号本身。
 */
@Data
@Schema(description = "登录用户")
@TableName("`user`")
public class User {

    /**
     * 主键。对应表字段 id。
     */
    @Schema(description = "用户主键", example = "1")
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 登录名。对应表字段 username，唯一。
     */
    @Schema(description = "登录名", example = "admin")
    private String username;

    /**
     * BCrypt 密码哈希。对应表字段 password。
     * 登录时只用来和用户输入做校验，成功后的 JSON 里不会带这个字段。
     */
    @Schema(description = "BCrypt 密码哈希，接口不返回")
    private String password;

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
     * 已删除账号按用户名查不到，登录失败文案仍是「用户名或密码错误」。
     */
    @Schema(description = "删除标记：0 正常，1 已删", example = "0")
    @TableLogic
    private Integer deleted;
}
