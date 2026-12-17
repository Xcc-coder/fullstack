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
}
