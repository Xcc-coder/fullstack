package com.minishop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.minishop.entity.UserRole;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 用户角色关联表 Mapper。
 * <p>
 * 给用户改角色时，先按 user_id 删掉旧关联，再插入新的 role_id。
 * 这张表没有 deleted 字段，解除关系就是物理删除关联行。
 */
@Mapper
public interface UserRoleMapper extends BaseMapper<UserRole> {

    /**
     * 删除某个用户的全部角色关联。
     *
     * @param userId 用户主键
     * @return 删掉的行数
     */
    @Delete("DELETE FROM user_role WHERE user_id = #{userId}")
    int deleteByUserId(@Param("userId") Long userId);
}
