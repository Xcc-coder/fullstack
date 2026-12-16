package com.minishop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.minishop.entity.Category;
import org.apache.ibatis.annotations.Mapper;

/**
 * 分类表的 Mapper。
 * <p>
 * Mapper 负责和数据库说话。继承 BaseMapper&lt;Category&gt; 之后，
 * 单表的增删改查方法已经由 MyBatis Plus 提供，例如 selectList、selectById。
 * 这一步只查未删除分类，所以接口里暂时不用自己写 SQL，也不用 XML。
 * <p>
 * @Mapper 表示：这是一个 MyBatis 的 Mapper 接口。
 * 启动类上的 @MapperScan("com.minishop.mapper") 会扫描到它，并交给 Spring 管理。
 */
@Mapper
public interface CategoryMapper extends BaseMapper<Category> {
    // 这一步没有复杂查询，所以这里是空的。以后按分类名模糊搜索时，再在这里加方法。
}
