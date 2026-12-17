package com.minishop.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 权限点实体，对应数据库表 permission。
 * <p>
 * 这一步把「能做什么」收成权限编码，例如 category:delete。
 * Controller 方法上的 @RequirePermission 填的就是这个 code。
 * 前端按钮也按同一套 code 决定显示或隐藏。
 */
@Data
@Schema(description = "权限点")
@TableName("`permission`")
public class Permission {

    /**
     * 主键。对应表字段 id。
     */
    @Schema(description = "权限主键", example = "5")
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 权限编码。对应表字段 code，唯一。约定写成 资源:动作。
     */
    @Schema(description = "权限编码", example = "category:delete")
    private String code;

    /**
     * 权限显示名。对应表字段 name。
     */
    @Schema(description = "权限名", example = "删除分类")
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
     * 已删除权限不再拦截通过，也不再返回给前端。
     */
    @Schema(description = "删除标记：0 正常，1 已删", example = "0")
    @TableLogic
    private Integer deleted;
}
