package com.minishop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.minishop.entity.Product;
import org.apache.ibatis.annotations.Mapper;

/**
 * 商品表的 Mapper。
 * <p>
 * 继承 BaseMapper&lt;Product&gt; 之后，insert、selectById、selectList、updateById 这些单表方法已经由 MyBatis Plus 提供。
 * 列表、详情、新增、修改、删除都走这些现成方法，所以接口里不用自己写 SQL，也不用 XML。
 * 因为实体上有 @TableLogic，查询和更新会自动带上 deleted = 0。deleteById 会把 deleted 改成 1。
 * <p>
 * @Mapper 表示这是 MyBatis 的 Mapper。启动类上的 @MapperScan("com.minishop.mapper") 会扫描到它。
 */
@Mapper
public interface ProductMapper extends BaseMapper<Product> {
    // 列表用 selectList，详情和回查用 selectById，新增用 insert，修改用 updateById，删除用 deleteById。
}
