package com.minishop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.minishop.entity.Category;
import org.apache.ibatis.annotations.Mapper;

/**
 * 分类表的 Mapper。
 * <p>
 * Mapper 负责和数据库说话。继承 BaseMapper&lt;Category&gt; 之后，
 * 单表的增删改查方法已经由 MyBatis Plus 提供，例如 selectList、selectById、insert、updateById、deleteById。
 * 列表、按 id 查询、新增、修改、软删除都走这些现成方法，所以接口里暂时不用自己写 SQL，也不用 XML。
 * 因为实体上有 @TableLogic：
 * 查询和更新会自动带上 deleted = 0；deleteById 会改写成 UPDATE deleted = 1，不会物理删行。
 * <p>
 * @Mapper 表示：这是一个 MyBatis 的 Mapper 接口。
 * 启动类上的 @MapperScan("com.minishop.mapper") 会扫描到它，并交给 Spring 管理。
 */
@Mapper
public interface CategoryMapper extends BaseMapper<Category> {
    // 列表用 selectList，新增用 insert，修改用 updateById，软删除用 deleteById，按 id 回查用 selectById。
    // 这些都来自 BaseMapper。deleteById 在 @TableLogic 下是软删除，不是 DELETE FROM。
}
