package com.minishop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.minishop.entity.ShopOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 订单主表的 Mapper。
 * <p>
 * 继承 BaseMapper&lt;ShopOrder&gt; 之后，insert、selectById、selectPage 这些单表方法已经由 MyBatis Plus 提供。
 * 下单用 insert；详情和回查用 selectById；我的订单列表用 selectPage。
 * 取消订单走 {@link #markCancelledIfPending}：只有仍是待支付的订单才会改成已取消。
 * 因为实体上有 @TableLogic，查询会自动带上 deleted = 0。
 * 自己写的 @Update 不会自动带逻辑删除条件，所以 SQL 里显式写了 deleted = 0。
 * <p>
 * @Mapper 表示这是 MyBatis 的 Mapper。启动类上的 @MapperScan("com.minishop.mapper") 会扫描到它。
 */
@Mapper
public interface ShopOrderMapper extends BaseMapper<ShopOrder> {
    // 下单用 insert，详情和回查用 selectById，列表用 selectPage。

    /**
     * 把待支付订单改成已取消。
     * <p>
     * 对应 SQL 大意：
     * <pre>
     * UPDATE shop_order
     * SET status = 40
     * WHERE id = #{id}
     *   AND user_id = #{userId}
     *   AND status = 10
     *   AND deleted = 0
     * </pre>
     * 把「仍是待支付」放进 WHERE，是为了防止连点两次取消，库存被加回去两次。
     * 影响行数为 1：这次取消成功。影响行数为 0：订单不存在、不是自己的、或已经不是待支付。
     *
     * @param id     订单 id
     * @param userId 当前登录用户 id
     * @return 实际更新的行数
     */
    @Update("""
            UPDATE shop_order
            SET status = 40
            WHERE id = #{id}
              AND user_id = #{userId}
              AND status = 10
              AND deleted = 0
            """)
    int markCancelledIfPending(@Param("id") Long id, @Param("userId") Long userId);
}
