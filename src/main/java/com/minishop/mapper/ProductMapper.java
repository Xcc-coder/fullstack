package com.minishop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.minishop.entity.Product;
import org.apache.ibatis.annotations.Mapper;

/**
 * 商品表的 Mapper。
 * <p>
 * 继承 BaseMapper&lt;Product&gt; 之后，insert、selectById、selectList 这些单表方法已经由 MyBatis Plus 提供。
 * 列表和新增都走这些现成方法，所以接口里不用自己写 SQL，也不用 XML。
 * <p>
 * @Mapper 表示这是 MyBatis 的 Mapper。启动类上的 @MapperScan("com.minishop.mapper") 会扫描到它。
 */
@Mapper
public interface ProductMapper extends BaseMapper<Product> {
    // 列表用 selectList，新增用 insert，插入后再用 selectById 把数据库生成的时间和主键读回来。
}
