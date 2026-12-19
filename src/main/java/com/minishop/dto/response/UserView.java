package com.minishop.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 管理端返回的用户信息。
 * <p>
 * 故意不包含 password。库里存的是 BCrypt 哈希，接口无论列表还是详情都不能把哈希带回前端。
 * 角色通过 roles 返回，方便页面显示，也方便修改时回填勾选框。
 */
@Data
@Schema(description = "管理端用户信息，不含密码")
public class UserView {

    /**
     * 用户主键。
     */
    @Schema(description = "用户主键", example = "1")
    private Long id;

    /**
     * 登录名。
     */
    @Schema(description = "登录名", example = "admin")
    private String username;

    /**
     * 创建时间。
     */
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    /**
     * 更新时间。
     */
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;

    /**
     * 当前挂上的未删除角色。没有角色时返回空数组。
     */
    @Schema(description = "当前角色列表")
    private List<RoleOptionView> roles = new ArrayList<>();
}
