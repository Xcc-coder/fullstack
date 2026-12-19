package com.minishop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.minishop.entity.ShopOrder;
import org.apache.ibatis.annotations.Mapper;

/**
 * 订单主表的 Mapper。
 * <p>
 * 继承 BaseMapper&lt;ShopOrder&gt; 之后，insert、selectById 这些单表方法已经由 MyBatis Plus 提供。
 * 下单用 insert；按下单后的 id 回查、按 id 看详情用 selectById。
 * 因为实体上有 @TableLogic，查询会自动带上 deleted = 0。
 * <p>
 * @Mapper 表示这是 MyBatis 的 Mapper。启动类上的 @MapperScan("com.minishop.mapper") 会扫描到它。
 */
@Mapper
public interface ShopOrderMapper extends BaseMapper<ShopOrder> {
    // 下单用 insert，详情和回查用 selectById。这一步还不做订单列表。
}
