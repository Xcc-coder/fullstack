package com.minishop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.minishop.entity.Product;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 商品表的 Mapper。
 * <p>
 * 继承 BaseMapper&lt;Product&gt; 之后，insert、selectById、selectList、updateById 这些单表方法已经由 MyBatis Plus 提供。
 * 列表分页用 selectPage，详情和回查用 selectById，新增用 insert，修改用 updateById，删除用 deleteById。
 * 下单扣库存不用「先查出库存再写回」，而是走 {@link #deductStockIfEnough}：
 * 一条 UPDATE 同时判断库存够不够，避免两个人同时买最后几件时超卖。
 * 取消订单回补库存走 {@link #restoreStock}。
 * 分页插件会改写 selectPage 的 SQL。分类列表不走这个 Mapper。
 * 因为实体上有 @TableLogic，查询和更新会自动带上 deleted = 0。deleteById 会把 deleted 改成 1。
 * 自己写的 @Update 不会自动带逻辑删除条件，所以 SQL 里显式写了 deleted = 0。
 * <p>
 * @Mapper 表示这是 MyBatis 的 Mapper。启动类上的 @MapperScan("com.minishop.mapper") 会扫描到它。
 */
@Mapper
public interface ProductMapper extends BaseMapper<Product> {
    // 列表分页用 selectPage，详情和回查用 selectById，新增用 insert，修改用 updateById，删除用 deleteById。

    /**
     * 库存足够时才扣减。
     * <p>
     * 对应 SQL 大意：
     * <pre>
     * UPDATE product
     * SET stock = stock - #{quantity}
     * WHERE id = #{id}
     *   AND deleted = 0
     *   AND status = 1
     *   AND stock >= #{quantity}
     * </pre>
     * InnoDB 执行这条 UPDATE 时会锁住这一行。另一个请求要等这把锁释放后，再按新库存判断。
     * 影响行数为 1：扣减成功。影响行数为 0：商品不存在、已删、已下架，或库存已经不够。
     *
     * @param id       商品 id
     * @param quantity 本次扣减数量，必须大于 0
     * @return 实际更新的行数
     */
    @Update("""
            UPDATE product
            SET stock = stock - #{quantity}
            WHERE id = #{id}
              AND deleted = 0
              AND status = 1
              AND stock >= #{quantity}
            """)
    int deductStockIfEnough(@Param("id") Long id, @Param("quantity") int quantity);

    /**
     * 取消订单时把库存加回去。
     * <p>
     * 回补不要求商品仍上架。下单后商品即使下架或被逻辑删除，取消时仍应把数量加回这一行。
     * 这里按 id 更新，不写 deleted = 0，避免已删商品的库存再也回不来。
     * 影响行数为 0 表示商品行已经不存在，调用方应让整笔取消回滚。
     *
     * @param id       商品 id
     * @param quantity 本次加回的数量，必须大于 0
     * @return 实际更新的行数
     */
    @Update("""
            UPDATE product
            SET stock = stock + #{quantity}
            WHERE id = #{id}
            """)
    int restoreStock(@Param("id") Long id, @Param("quantity") int quantity);
}
