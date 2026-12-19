package com.minishop.service;

import com.minishop.exception.JwtDenyUnavailableException;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * 已退出 JWT 的 Redis 黑名单。
 * <p>
 * JWT 本身是无状态的：签名对、没过期，服务端默认就会认。
 * 只清前端 localStorage 不够，别人如果还拿着旧 token，过期前仍能调接口。
 * 退出时把这个 token 的 jti 写进 Redis，并设置 TTL，让黑名单在 token 原过期时间自动消失。
 * <p>
 * key：{@code minishop:jwt:deny:{jti}}
 * value：固定写成 {@code 1}，真正有意义的是 key 在不在。
 * 对应 redis-cli：
 * <pre>
 * SET minishop:jwt:deny:某个jti 1 EX 3600
 * EXISTS minishop:jwt:deny:某个jti
 * </pre>
 * 和商品列表缓存不同：黑名单查失败不能放行，否则已退出的 token 会重新生效。
 */
@Service
public class JwtDenyRedisService {

    private static final Logger log = LoggerFactory.getLogger(JwtDenyRedisService.class);

    /**
     * 黑名单 key 前缀。后面拼 JWT 的 jti。
     */
    public static final String KEY_PREFIX = "minishop:jwt:deny:";

    /**
     * 黑名单占位值。只用来让 SET 有内容，判断时看 key 是否存在。
     */
    private static final String DENY_VALUE = "1";

    /**
     * 字符串 Redis 客户端。
     */
    @Resource
    private StringRedisTemplate stringRedisTemplate;

    /**
     * 拼出某个 jti 的黑名单 key。
     *
     * @param jti JWT ID
     * @return 例如 minishop:jwt:deny:7c9e6679-7425-40de-944b-e07fc1f90ae7
     */
    public String buildKey(String jti) {
        return KEY_PREFIX + jti;
    }

    /**
     * 把某个 token 加入黑名单，存活时间等于它原来还剩多久过期。
     * token 已经过期时不必再写 Redis。
     *
     * @param jti JWT ID
     * @param ttl 剩余有效时间
     */
    public void deny(String jti, Duration ttl) {
        if (jti == null || jti.isBlank() || ttl == null || ttl.isZero() || ttl.isNegative()) {
            return;
        }
        String key = buildKey(jti);
        try {
            stringRedisTemplate.opsForValue().set(key, DENY_VALUE, ttl);
        } catch (Exception ex) {
            log.error("写入 JWT 黑名单失败。key={}", key, ex);
            throw new JwtDenyUnavailableException("退出登录暂时不可用，请确认 Redis 已启动", ex);
        }
    }

    /**
     * 判断某个 jti 是否已经退出。
     * Redis 异常时抛出 JwtDenyUnavailableException，调用方不能当成「未退出」。
     *
     * @param jti JWT ID
     * @return true 表示已经退出，这个 token 不能再用
     */
    public boolean isDenied(String jti) {
        if (jti == null || jti.isBlank()) {
            return false;
        }
        String key = buildKey(jti);
        try {
            Boolean exists = stringRedisTemplate.hasKey(key);
            return Boolean.TRUE.equals(exists);
        } catch (Exception ex) {
            log.error("读取 JWT 黑名单失败。key={}", key, ex);
            throw new JwtDenyUnavailableException("登录校验暂时不可用，请确认 Redis 已启动", ex);
        }
    }
}
