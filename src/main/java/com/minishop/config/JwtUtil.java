package com.minishop.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import java.util.UUID;

/**
 * JWT 工具。
 * <p>
 * 登录成功后签发 token。后续请求把 token 放在 Authorization: Bearer xxx。
 * token 里放用户 id、用户名和 jti。jti 是这一次签发的唯一编号，退出时用它写入 Redis 黑名单。
 * 服务端用同一把密钥校验签名和过期时间。
 * 这一步不做刷新 token，过期后重新登录即可。
 */
@Component
public class JwtUtil {

    /**
     * JWT 配置，含密钥和过期小时数。
     */
    @Resource
    private JwtProperties jwtProperties;

    /**
     * 按配置里的 secret 生成 HS256 密钥。
     *
     * @return HMAC 密钥
     */
    private SecretKey signingKey() {
        // JJWT 要求 HS256 密钥足够长。配置里的本地学习密钥已经按这个长度准备。
        byte[] bytes = jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(bytes);
    }

    /**
     * 签发登录 token。
     *
     * @param userId   用户主键
     * @param username 登录名
     * @return JWT 字符串
     */
    public String createToken(Long userId, String username) {
        long now = System.currentTimeMillis();
        long expireMillis = jwtProperties.getExpireHours() * 60L * 60L * 1000L;
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("username", username)
                // jti：JWT ID。同一用户多次登录会得到不同 jti，退出只作废当前这一张 token。
                .id(UUID.randomUUID().toString())
                .issuedAt(new Date(now))
                .expiration(new Date(now + expireMillis))
                .signWith(signingKey())
                .compact();
    }

    /**
     * 解析并校验 token。签名不对或已过期会抛异常，调用方按未登录处理。
     *
     * @param token JWT 字符串
     * @return token 里的声明
     */
    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(signingKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * 计算 token 距离过期还剩多久。
     * 已经过期或没有过期时间时返回 Duration.ZERO。
     *
     * @param claims 已解析的声明
     * @return 剩余有效时间
     */
    public Duration remainingTtl(Claims claims) {
        if (claims == null || claims.getExpiration() == null) {
            return Duration.ZERO;
        }
        long remainMillis = claims.getExpiration().getTime() - System.currentTimeMillis();
        if (remainMillis <= 0L) {
            return Duration.ZERO;
        }
        return Duration.ofMillis(remainMillis);
    }
}
