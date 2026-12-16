package com.minishop;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration;

/**
 * 简易商城后端的启动类。
 * <p>
 * 它相当于整个 Java 进程的入口：main 方法一跑，Spring Boot 就会创建 IoC 容器、
 * 自动配置 Web（内嵌 Tomcat）、扫描本包及子包里的组件，然后监听 application.yml 里的端口。
 * <p>
 * 这一步相对骨架做了什么：
 * <ul>
 *   <li>已经打开数据源和 MyBatis Plus 自动配置。启动时会按 application.yml 去连本机 MySQL。
 *       库没开、端口不对或账号密码不对，应用会启动失败，这是预期行为。</li>
 *   <li>Redis 仍然排除。这一步只读分类，还不做缓存和登录态；本机 Redis 没开也不该挡住启动。</li>
 *   <li>@MapperScan 告诉 MyBatis Plus：去 com.minishop.mapper 包里找 Mapper 接口，
 *       给它们生成代理对象，后面 Service 才能注入 CategoryMapper。</li>
 * </ul>
 */
@SpringBootApplication(exclude = {
        // 排除 Redis 连接自动配置：不再创建 RedisConnectionFactory。
        // 这一步不接 Redis；下一步做缓存或登录时再删掉这两行。
        RedisAutoConfiguration.class,
        // 排除 Redis Repository 自动配置：它是 Spring Data Redis 的配套，和上面一起关掉，避免半开半关。
        RedisRepositoriesAutoConfiguration.class
}, excludeName = {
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
        // 把启动类交给 Spring Boot：由它创建容器、读取 application.yml、连接 MySQL、启动内嵌 Tomcat。
        SpringApplication.run(MiniShopApplication.class, args);
    }
}
