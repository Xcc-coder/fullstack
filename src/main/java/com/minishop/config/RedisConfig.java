package com.minishop.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * Redis 基础配置。
 * <p>
 * 接通 Spring Data Redis 之后，Boot 会按 application.yml 的 spring.data.redis
 * 自动创建 RedisConnectionFactory、RedisTemplate、StringRedisTemplate。
 * 这里再显式注册一份 RedisTemplate，把 key / value 都设成字符串序列化，
 * 用 redis-cli 直接 GET 商品列表缓存时能看到 JSON，而不是 JDK 序列化后的乱码。
 * <p>
 * 商品列表缓存、购物车、JWT 黑名单都注入 StringRedisTemplate。
 * 列表缓存用 String 存 JSON。购物车用 Hash：一个用户一把 key，field 是商品 id，value 是数量。
 * Hash 的 field / value 同样按字符串序列化，redis-cli 里执行 HGETALL 能直接看到数字。
 * 退出登录用 String：key 为 minishop:jwt:deny:{jti}，TTL 等于 token 剩余有效时间。
 * <p>
 * 这一步不做：分布式锁、缓存击穿互斥。
 */
@Configuration
public class RedisConfig {

    /**
     * 字符串版 RedisTemplate。
     * <p>
     * key、value、hash key、hash value 全部用 StringRedisSerializer。
     * 没有这一步时，默认 RedisTemplate 用 JDK 序列化，redis-cli 里不容易读。
     *
     * @param connectionFactory Spring Data Redis 自动配置出来的连接工厂
     * @return 已设好字符串序列化的 RedisTemplate
     */
    @Bean(name = "stringValueRedisTemplate")
    public RedisTemplate<String, String> stringValueRedisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, String> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);

        // 用 UTF-8 字符串读写 key 和 value，方便对照 Knife4j 响应和 redis-cli 里的内容。
        StringRedisSerializer stringSerializer = new StringRedisSerializer();
        template.setKeySerializer(stringSerializer);
        template.setValueSerializer(stringSerializer);
        template.setHashKeySerializer(stringSerializer);
        template.setHashValueSerializer(stringSerializer);

        // 序列化器设完后必须初始化，否则第一次操作会报错。
        template.afterPropertiesSet();
        return template;
    }
}
