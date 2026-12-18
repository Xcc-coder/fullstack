package com.minishop.controller;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RedisTestController {

    private final StringRedisTemplate redisTemplate;

    public RedisTestController(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @GetMapping("/test/redis")
    public String testRedis() {

        // 写入 Redis
        redisTemplate.opsForValue().set("test:name", "xcc");

        // 从 Redis 读取
        String value = redisTemplate.opsForValue().get("test:name");

        return "Redis连接成功，读取到的数据：" + value;
    }
}
