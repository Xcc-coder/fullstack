package com.minishop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.minishop.entity.UserRole;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户角色关联表 Mapper。
 * <p>
 * 当前学习阶段没有改角色的接口，种子数据已经写好关联。
 * 保留这个 Mapper，是为了实体和表能对上，也方便以后按用户查关联行。
 */
@Mapper
public interface UserRoleMapper extends BaseMapper<UserRole> {
}
