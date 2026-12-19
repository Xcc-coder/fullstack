package com.minishop.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.minishop.config.JwtUtil;
import com.minishop.dto.response.AuthMeResult;
import com.minishop.dto.request.LoginRequest;
import com.minishop.dto.response.LoginResult;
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
 * 校验通过后签发 JWT，并带上当前角色和权限。
 * 角色权限不写进 token：每次 /me 和业务请求都按库里的关联再查一遍。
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
     * 角色和权限查询。登录成功和 /me 都从这里取当前用户能做什么。
     */
    @Resource
    private PermissionService permissionService;

    /**
     * 登录。
     *
     * @param request 用户名和明文密码
     * @return token、用户名、角色和权限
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
        // 登录成功后立刻带上角色和权限，前端可以马上决定显示哪些按钮。
        result.setRoles(permissionService.listRoles(user.getId()));
        result.setPermissions(permissionService.listPermissions(user.getId()));
        return result;
    }

    /**
     * 返回当前登录用户、角色和权限。
     * 用户名来自拦截器解析后的 token。再按用户名查一次未删除用户，拿到用户 id 后查角色权限。
     * 账号在登录后被删除时，这里按未登录处理。
     *
     * @param username 拦截器放入请求属性的登录名
     * @return 当前用户、角色和权限
     */
    public AuthMeResult me(String username) {
        if (username == null || username.isBlank()) {
            throw new UnauthorizedException("请先登录");
        }
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        User user = userMapper.selectOne(wrapper);
        if (user == null) {
            throw new UnauthorizedException("请先登录");
        }
        AuthMeResult result = new AuthMeResult();
        result.setUsername(user.getUsername());
        result.setRoles(permissionService.listRoles(user.getId()));
        result.setPermissions(permissionService.listPermissions(user.getId()));
        return result;
    }
}
