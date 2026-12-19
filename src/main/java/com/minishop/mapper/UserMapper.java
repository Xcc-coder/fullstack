package com.minishop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.minishop.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 用户表的 Mapper。
 * <p>
 * 登录时按 username 查一条未删除用户。继承 BaseMapper 后，selectOne、selectById 已经够用。
 * 实体上有 @TableLogic，普通查询会自动带 deleted = 0。
 * <p>
 * 新增用户时还要检查「这个登录名是不是已经被占用」。
 * 唯一约束 uk_username 不管 deleted 是 0 还是 1，已删除账号仍然占着这个名字。
 * 所以这里单独写一条忽略逻辑删除的查询，避免插入时撞上数据库唯一键，变成难懂的 500。
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {

    /**
     * 按登录名查找任意一行，包括已经软删除的账号。
     *
     * @param username 登录名
     * @return 找到时返回用户 id；没有这一行时返回 null
     * <p>
     * 这里故意不加 deleted = 0。自定义 @Select 不会自动拼上逻辑删除条件，正好能查到已删账号占用的名字。
     */
    @Select("""
            SELECT id
            FROM `user`
            WHERE username = #{username}
            LIMIT 1
            """)
    Long findIdByUsernameIgnoreDeleted(@Param("username") String username);

    /**
     * 统计当前还有多少个未删除的管理员账号。
     * 删除用户、或拿掉某人的 ADMIN 角色之前，用它判断会不会把系统里最后一个管理员弄没。
     *
     * @return 未删除且挂着未删除 ADMIN 角色的用户数
     * <p>
     * 这是手写 SQL，必须自己写 u.deleted = 0、r.deleted = 0。MyBatis Plus 不会给 @Select 自动加逻辑删除条件。
     */
    @Select("""
            SELECT COUNT(DISTINCT u.id)
            FROM `user` u
            INNER JOIN user_role ur ON ur.user_id = u.id
            INNER JOIN `role` r ON r.id = ur.role_id
            WHERE u.deleted = 0
              AND r.deleted = 0
              AND r.code = 'ADMIN'
            """)
    int countActiveAdmins();
}
