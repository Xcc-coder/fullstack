package com.minishop;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 简易商城后端的启动类。
 * <p>
 * 它相当于整个 Java 进程的入口：main 方法一跑，Spring Boot 就会创建 IoC 容器、
 * 自动配置 Web（内嵌 Tomcat）、扫描本包及子包里的组件，然后监听 application.yml 里的端口。
 * <p>
 * 这一步相对上一版做了什么：
 * <ul>
 *   <li>数据源和 MyBatis Plus 自动配置继续打开。启动时会按 application.yml 去连本机 MySQL。
 *       库没开、端口不对或账号密码不对，应用会启动失败，这是预期行为。</li>
 *   <li>Redis 自动配置已经打开。Spring Data Redis 会按 application.yml 的
 *       spring.data.redis 创建连接工厂，并自动装配 RedisTemplate / StringRedisTemplate。
 *       商品列表缓存走 StringRedisTemplate。Redis 没开时，列表查询会退回数据库，
     *       不会因为缓存失败把接口打成 500。
     *       购物车也走 StringRedisTemplate，用 Hash 按用户保存商品 id 和数量。
     *       购物车数据只在 Redis 里，Redis 没开时购物车接口会失败，不会假装成空购物车。
     *       下单成功后会清空当前用户的购物车 Hash。
     *       退出登录会把当前 JWT 的 jti 写入 Redis 黑名单，TTL 等于 token 剩余有效时间。</li>
 *   <li>@MapperScan 告诉 MyBatis Plus：去 com.minishop.mapper 包里找 Mapper 接口，
 *       给它们生成代理对象，后面 Service 才能注入 CategoryMapper / ProductMapper /
 *       ShopOrderMapper / OrderItemMapper。
     *       下单写订单、写明细、扣库存使用 Spring 的 @Transactional，由数据源自动配置带上的事务管理器执行。
     *       扣库存走条件更新，库存不够时影响行数为 0，整单回滚，避免并发超卖。
     *       取消待支付订单也走事务：先把状态改成已取消，再回补库存。
     *       用户、角色管理会同时写账号 / 角色表和中间表，同样放在事务里。返回用户时不带密码。
     *       删除分类前会检查下面还有没有未删除商品。商品列表可按关键字搜索，返回结果带分类名。</li>
 * </ul>
 */
@SpringBootApplication(excludeName = {
        // 排除 Knife4j 4.5.0 自带的自动配置。
        // 它会注册 Knife4jOpenApiCustomizer，而这个类按 List 调用 springdoc 2.8 已改成 Set 的 getGroupConfigs()，
        // 访问 /v3/api-docs 时会 NoSuchMethodError，文档页随之 500。
        // 兼容实现改由 Knife4jCompatConfig 提供。
        "com.github.xiaoymin.knife4j.spring.configuration.Knife4jAutoConfiguration"
})
// 扫描 Mapper 接口所在包。没有这一行，@Mapper 有时也能扫到，但显式写上更清楚，也和课程写法一致。
@MapperScan("com.minishop.mapper")
public class MiniShopApplication {

    /**
     * Java 程序入口。IDEA 里点这个方法旁边的绿色三角，或命令行执行打包后的 jar，都会进到这里。
     *
     * @param args 命令行参数。本地学习阶段一般不用传；需要临时改端口时可以传 --server.port=8081
     */
    public static void main(String[] args) {
        // 把启动类交给 Spring Boot：由它创建容器、读取 application.yml、连接 MySQL、准备 Redis、启动内嵌 Tomcat。
        SpringApplication.run(MiniShopApplication.class, args);
    }
}
