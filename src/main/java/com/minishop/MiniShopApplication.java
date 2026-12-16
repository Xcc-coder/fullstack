package com.minishop;

import com.baomidou.mybatisplus.autoconfigure.MybatisPlusAutoConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;

/**
 * 简易商城后端的启动类。
 * <p>
 * 它相当于整个 Java 进程的入口：main 方法一跑，Spring Boot 就会创建 IoC 容器、
 * 自动配置 Web（内嵌 Tomcat）、扫描本包及子包里的组件，然后监听 8080 端口。
 * <p>
 * 为什么现在这样写：
 * <ul>
 *   <li>课程要求启动类名叫 MiniShopApplication，包名 com.minishop。</li>
 *   <li>这一步只搭架子，不接 MySQL、不接 Redis。所以在 @SpringBootApplication 上
 *       排除数据源和 Redis 的自动配置。否则 classpath 上已经有 JDBC、MyBatis Plus、
 *       Redis 依赖时，Spring Boot 会在启动阶段去创建连接；本机库没开或密码还是占位，
 *       应用会直接起不来。</li>
 *   <li>下一步真正连库时，删掉下面 exclude 里的这些类，并改好 application.yml 里的账号密码。</li>
 * </ul>
 */
@SpringBootApplication(exclude = {
        // 排除数据源自动配置：不再根据 spring.datasource.* 去创建 DataSource。
        // 没有 DataSource，就不会在启动时连 MySQL。
        DataSourceAutoConfiguration.class,
        // 排除数据源事务管理器：它依赖 DataSource，数据源关掉后这个也一起关掉，避免启动报错。
        DataSourceTransactionManagerAutoConfiguration.class,
        // 排除 MyBatis Plus 自动配置：它同样依赖数据源才能创建 SqlSessionFactory。
        // 依赖已经在 pom.xml 里，只是这一步先不启用。下一步打开数据源时，把这一行也删掉。
        MybatisPlusAutoConfiguration.class,
        // 排除 Redis 连接自动配置：不再创建 RedisConnectionFactory，本机 Redis 没开也不影响启动。
        RedisAutoConfiguration.class,
        // 排除 Redis Repository 自动配置：它是 Spring Data Redis 的配套，和上面一起关掉，避免半开半关。
        RedisRepositoriesAutoConfiguration.class
})
public class MiniShopApplication {

    /**
     * Java 程序入口。IDEA 里点这个方法旁边的绿色三角，或命令行执行打包后的 jar，都会进到这里。
     *
     * @param args 命令行参数。本地学习阶段一般不用传；需要临时改端口时可以传 --server.port=8081
     */
    public static void main(String[] args) {
        // 把启动类交给 Spring Boot：由它创建容器、读取 application.yml、启动内嵌 Tomcat。
        SpringApplication.run(MiniShopApplication.class, args);
    }
}
