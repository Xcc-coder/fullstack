package com.minishop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.minishop.entity.OrderItem;
import org.apache.ibatis.annotations.Mapper;

/**
 * 订单明细表的 Mapper。
 * <p>
 * 继承 BaseMapper&lt;OrderItem&gt; 之后，insert、selectList 已经由 MyBatis Plus 提供。
 * 下单时按商品逐行 insert；看订单详情时按 order_id 查出全部明细。
 * 这张表没有 @TableLogic，查询不会自动加 deleted 条件。
 * <p>
 * @Mapper 表示这是 MyBatis 的 Mapper。启动类上的 @MapperScan("com.minishop.mapper") 会扫描到它。
 */
@Mapper
public interface OrderItemMapper extends BaseMapper<OrderItem> {
    // 下单用 insert，详情用 selectList 按 order_id 过滤。
}
