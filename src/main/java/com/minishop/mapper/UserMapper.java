package com.minishop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.minishop.entity.User;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户表的 Mapper。
 * <p>
 * 登录时按 username 查一条未删除用户。继承 BaseMapper 后，selectOne、selectById 已经够用，不必手写 SQL。
 * 实体上有 @TableLogic，查询会自动带 deleted = 0。
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {
    // 登录和 /api/auth/me 按用户名查询用 selectOne。这一步不做用户增删改接口。
}
