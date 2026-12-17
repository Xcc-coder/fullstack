package com.minishop.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.minishop.config.JwtUtil;
import com.minishop.dto.AuthMeResult;
import com.minishop.dto.LoginRequest;
import com.minishop.dto.LoginResult;
import com.minishop.entity.User;
import com.minishop.exception.UnauthorizedException;
import com.minishop.mapper.UserMapper;
import jakarta.annotation.Resource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 登录业务。
 * <p>
 * 按用户名查出未删除用户，再用 BCrypt 校验密码。
 * 用户不存在、已删除、密码不对，都抛同一句「用户名或密码错误」。
 * 校验通过后签发 JWT，返回 token 和 username。
 */
@Service
public class AuthService {

    /**
     * 用户 Mapper。
     */
    @Resource
    private UserMapper userMapper;

    /**
     * BCrypt 校验器。
     */
    @Resource
    private PasswordEncoder passwordEncoder;

    /**
     * JWT 工具。
     */
    @Resource
    private JwtUtil jwtUtil;

    /**
     * 登录。
     *
     * @param request 用户名和明文密码
     * @return token 和用户名
     */
    public LoginResult login(LoginRequest request) {
        String username = request.getUsername().trim();
        String rawPassword = request.getPassword();

        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        // TableLogic 会自动加上 deleted = 0。已删除账号这里查不到。
        User user = userMapper.selectOne(wrapper);

        // 用户不存在或密码不对，都返回同一句提示，避免泄露「这个用户名存在」。
        if (user == null || user.getPassword() == null
                || !passwordEncoder.matches(rawPassword, user.getPassword())) {
            throw new UnauthorizedException("用户名或密码错误");
        }

        LoginResult result = new LoginResult();
        result.setUsername(user.getUsername());
        result.setToken(jwtUtil.createToken(user.getId(), user.getUsername()));
        return result;
    }

    /**
     * 返回当前登录名。用户名来自拦截器解析后的 token，不再查一次密码。
     *
     * @param username 拦截器放入请求属性的登录名
     * @return 当前用户
     */
    public AuthMeResult me(String username) {
        if (username == null || username.isBlank()) {
            throw new UnauthorizedException("请先登录");
        }
        AuthMeResult result = new AuthMeResult();
        result.setUsername(username);
        return result;
    }
}
