package com.minishop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.minishop.entity.Role;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 角色表 Mapper。
 * <p>
 * 登录后要按用户查出角色。user 和 role 是多对多，所以这里手写一条联表查询。
 * 已删除角色不返回。user_role 没有逻辑删除字段，按关联行直接连接即可。
 */
@Mapper
public interface RoleMapper extends BaseMapper<Role> {

    /**
     * 查出某个用户当前拥有的未删除角色。
     *
     * @param userId 用户主键
     * @return 角色列表，按 id 升序；没有角色时返回空列表
     */
    @Select("""
            SELECT r.id, r.code, r.name, r.created_at, r.updated_at, r.deleted
            FROM `role` r
            INNER JOIN user_role ur ON ur.role_id = r.id
            WHERE ur.user_id = #{userId}
              AND r.deleted = 0
            ORDER BY r.id
            """)
    List<Role> listByUserId(@Param("userId") Long userId);

    /**
     * 按角色编码查找任意一行，包括已经软删除的角色。
     * 唯一约束 uk_role_code 不管 deleted，已删除角色仍然占着这个编码。
     *
     * @param code 角色编码
     * @return 找到时返回角色 id；没有这一行时返回 null
     * <p>
     * 自定义 @Select 不会自动拼上 deleted = 0，所以已删除角色占用的编码也能查到。
     */
    @Select("""
            SELECT id
            FROM `role`
            WHERE code = #{code}
            LIMIT 1
            """)
    Long findIdByCodeIgnoreDeleted(@Param("code") String code);

    /**
     * 统计还有多少个未删除用户挂着这个角色。
     * 删除角色前如果人数大于 0，应先把这些人改到别的角色，避免留下无人认领的关联，或把正在用的角色删掉。
     *
     * @param roleId 角色主键
     * @return 挂着该角色的未删除用户数
     */
    @Select("""
            SELECT COUNT(DISTINCT u.id)
            FROM user_role ur
            INNER JOIN `user` u ON u.id = ur.user_id
            WHERE ur.role_id = #{roleId}
              AND u.deleted = 0
            """)
    int countActiveUsers(@Param("roleId") Long roleId);
}
