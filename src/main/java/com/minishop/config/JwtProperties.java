package com.minishop.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 读取 application.yml 里的 JWT 配置。
 * <p>
 * secret 是签发 token 的密钥，必须和校验时用的是同一串。
 * 本地学习可以写在配置文件里；不要把生产环境密钥提交到公开仓库。
 * expireHours 是 token 有效小时数，过期后需要重新登录。
 */
@Data
@Component
@ConfigurationProperties(prefix = "minishop.jwt")
public class JwtProperties {

    /**
     * HS256 密钥。长度至少 32 字节，否则 JJWT 会拒绝签发。
     */
    private String secret;

    /**
     * token 有效期，单位小时。
     */
    private long expireHours = 24;
}
