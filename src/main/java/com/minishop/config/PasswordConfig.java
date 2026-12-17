package com.minishop.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 密码哈希配置。
 * <p>
 * BCrypt 会给每次哈希加随机盐，所以同一个明文每次生成的哈希都可以不同。
 * 登录时不把明文再哈希成“看起来一样的字符串”去比，而是用 matches：
 * 它从库里的哈希中取出盐，再算一遍，对得上才算密码正确。
 * 数据库里只保存哈希，即使表被看到，也不能直接还原出登录密码。
 */
@Configuration
public class PasswordConfig {

    /**
     * 提供 BCrypt 编码器。登录校验注入这个 Bean。
     *
     * @return BCrypt 密码编码器
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
