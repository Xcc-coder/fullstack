package com.minishop.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.minishop.dto.request.UserCreateRequest;
import com.minishop.dto.request.UserUpdateRequest;
import com.minishop.dto.response.RoleOptionView;
import com.minishop.dto.response.UserView;
import com.minishop.entity.Role;
import com.minishop.entity.User;
import com.minishop.entity.UserRole;
import com.minishop.exception.BadRequestException;
import com.minishop.exception.UserNotFoundException;
import com.minishop.mapper.RoleMapper;
import com.minishop.mapper.UserMapper;
import com.minishop.mapper.UserRoleMapper;
import jakarta.annotation.Resource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 用户管理业务。
 * <p>
 * 登录接口只验证「这个人是谁」。这里负责维护账号本身：新增、改名、改密码、分配角色、软删除。
 * 密码入库前必须经过 BCrypt。返回给前端的 UserView 不含 password。
 * <p>
 * 写 user 和写 user_role 放在同一个事务里。
 * 分配角色采用「整表替换」：先删掉该用户全部旧关联，再写入这次提交的 roleIds。
 * 这样做的好处是：前端只要把勾选结果完整交上来，不必自己计算「这次新增了哪个角色、去掉了哪个角色」。
 */
@Service
public class UserAdminService {

    /**
     * 用户表。列表、详情、新增、修改、软删除都走这里。
     */
    @Resource
    private UserMapper userMapper;

    /**
     * 角色表。组装用户详情时，按 user_id 查出这个人当前挂着哪些角色。
     */
    @Resource
    private RoleMapper roleMapper;

    /**
     * 用户和角色的中间表。改角色、删用户时要清掉旧关联。
     */
    @Resource
    private UserRoleMapper userRoleMapper;

    /**
     * 角色管理业务。这里复用它的「角色是否存在」检查，以及把 Role 转成前端摘要。
     */
    @Resource
    private RoleAdminService roleAdminService;

    /**
     * BCrypt 编码器。新增用户、修改密码时，把明文变成哈希再入库。
     */
    @Resource
    private PasswordEncoder passwordEncoder;

    /**
     * 列出未删除用户，并带上各自角色。
     * <p>
     * 对应 GET /api/users/list。
     * 每个用户都会再查一次角色。当前学习数据量很小，这样写最直观。
     * 用户很多时，可以改成一次查出全部 user_role 再在内存里分组，这一步先不优化。
     *
     * @return 用户列表；没有数据时返回空列表，不是 null
     */
    public List<UserView> listActive() {
        // WHERE deleted = 0 ORDER BY id ASC。实体上虽有 @TableLogic，这里再写一次，读代码时能直接看到过滤条件。
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getDeleted, 0);
        wrapper.orderByAsc(User::getId);
        List<User> users = userMapper.selectList(wrapper);
        List<UserView> views = new ArrayList<>();
        if (users == null) {
            return views;
        }
        // 不要把 User 实体直接返回。实体里有 password 哈希，管理端也不该看到。
        for (User user : users) {
            views.add(toView(user));
        }
        return views;
    }

    /**
     * 按 id 查询一条未删除用户。
     * 找不到或已删除时抛 UserNotFoundException，最终 HTTP 404。
     *
     * @param id 用户主键
     * @return 用户信息，不含密码
     */
    public UserView getActiveById(Long id) {
        return toView(requireActive(id));
    }

    /**
     * 新增用户，并写入角色关联。
     * <p>
     * 步骤：
     * 1. 登录名 trim，并检查是否已被占用。唯一约束连已删除账号也算，所以不能只查 deleted = 0。
     * 2. 检查 roleIds 对应的角色都还在。
     * 3. 明文密码做 BCrypt 后插入 user。
     * 4. 写入 user_role。
     * 5. 再查一次，把数据库生成的时间带回前端。
     * <p>
     * 这些写操作在同一个事务里。第 4 步失败时，第 3 步插入的用户也会回滚。
     *
     * @param request 已通过校验的请求体
     * @return 新建后的用户
     */
    @Transactional(rollbackFor = Exception.class)
    public UserView create(UserCreateRequest request) {
        String username = request.getUsername().trim();
        // findIdByUsernameIgnoreDeleted 会查到已删除行。否则插入时撞上 uk_username，页面只能看到难懂的 500。
        if (userMapper.findIdByUsernameIgnoreDeleted(username) != null) {
            throw new BadRequestException("用户名已存在：" + username);
        }
        List<Long> roleIds = RoleAdminService.normalizeIds(request.getRoleIds());
        roleAdminService.requireRolesExist(roleIds);

        User user = new User();
        user.setUsername(username);
        // 明文只在内存里出现这一次。encode 会加上随机盐，库里看到的是哈希。
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setDeleted(0);
        // insert 成功后，MyBatis Plus 会把自增主键填回 user.id。
        userMapper.insert(user);

        replaceRoles(user.getId(), roleIds);
        // 再查一次：插入对象里的 createdAt / updatedAt 这时可能还是 null，因为时间由数据库默认值生成。
        return getActiveById(user.getId());
    }

    /**
     * 修改用户名、可选密码，并替换角色。
     * <p>
     * password 为空表示这次不改密码。roleIds 是修改后的完整角色集合。
     * 如果这次修改会拿掉系统里最后一个管理员，直接拒绝。
     *
     * @param request 已通过校验的请求体
     * @return 更新后的用户
     */
    @Transactional(rollbackFor = Exception.class)
    public UserView update(UserUpdateRequest request) {
        User existing = requireActive(request.getId());
        String username = request.getUsername().trim();
        Long occupiedId = userMapper.findIdByUsernameIgnoreDeleted(username);
        // 名字没改时，查到的就是自己，允许通过。改成别人已经占用的名字则拒绝。
        if (occupiedId != null && !occupiedId.equals(existing.getId())) {
            throw new BadRequestException("用户名已存在：" + username);
        }

        List<Long> roleIds = RoleAdminService.normalizeIds(request.getRoleIds());
        roleAdminService.requireRolesExist(roleIds);
        // 如果这次修改会让系统失去最后一个管理员，直接拒绝。
        // 否则 admin 给自己改成 VIEWER 后，就再也进不了用户管理页。
        refuseIfLastAdminWouldDisappear(existing.getId(), roleIds, false);

        // 只准备要改的字段。MyBatis Plus 默认不把 null 字段写进 UPDATE，所以不改密码时不要 setPassword。
        User toUpdate = new User();
        toUpdate.setId(existing.getId());
        toUpdate.setUsername(username);
        String rawPassword = request.getPassword();
        if (rawPassword != null && !rawPassword.isBlank()) {
            String password = rawPassword.trim();
            // 修改接口的 password 允许为空，所以长度检查放在 Service，而不是请求对象上的 @NotBlank。
            if (password.length() < 6 || password.length() > 50) {
                throw new BadRequestException("密码长度须在 6 到 50 个字符之间");
            }
            toUpdate.setPassword(passwordEncoder.encode(password));
        }
        int rows = userMapper.updateById(toUpdate);
        if (rows == 0) {
            // 并发期间这条可能刚被别人删掉。影响行数为 0 时按找不到处理，不要静默成功。
            throw new UserNotFoundException(existing.getId());
        }

        replaceRoles(existing.getId(), roleIds);
        return getActiveById(existing.getId());
    }

    /**
     * 软删除用户。
     * <p>
     * 软删除的意思：不执行 DELETE FROM user，只把 deleted 从 0 改成 1。
     * 行还留在表里，但登录和列表都只看未删除账号，所以删完后这个人不能再登录。
     * 不能删除当前登录账号，也不能删除最后一个管理员。
     *
     * @param id             要删除的用户 id
     * @param operatorUserId 当前登录用户 id
     * @return 被删除的用户 id
     */
    @Transactional(rollbackFor = Exception.class)
    public Long delete(Long id, Long operatorUserId) {
        User existing = requireActive(id);
        // 防止管理员把自己删掉后，当前会话立刻失效，也避免误操作把自己锁在系统外。
        if (operatorUserId != null && operatorUserId.equals(existing.getId())) {
            throw new BadRequestException("不能删除当前登录账号");
        }
        refuseIfLastAdminWouldDisappear(existing.getId(), List.of(), true);

        // 实体上有 @TableLogic 时，deleteById 会改写成 UPDATE user SET deleted = 1 WHERE id = ? AND deleted = 0。
        int rows = userMapper.deleteById(id);
        if (rows == 0) {
            throw new UserNotFoundException(id);
        }
        // 账号已经软删除。把角色关联清掉，避免已删用户还挂着 ADMIN。
        userRoleMapper.deleteByUserId(id);
        return id;
    }

    /**
     * 按 id 取出未删除用户。没有这条记录时抛 404 异常。
     *
     * @param id 用户主键
     * @return 未删除用户实体。这里仍带着 password，只在 Service 内部使用
     */
    private User requireActive(Long id) {
        if (id == null) {
            throw new UserNotFoundException(id);
        }
        // selectById 会自动加上 deleted = 0。id 不存在或已删除，这里都是 null。
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new UserNotFoundException(id);
        }
        return user;
    }

    /**
     * 把用户实体转成管理端视图。
     * 故意不拷贝 password。角色再查一次 user_role，保证列表和详情看到的是当前分配结果。
     *
     * @param user 未删除用户
     * @return 不含密码的用户视图
     */
    private UserView toView(User user) {
        UserView view = new UserView();
        view.setId(user.getId());
        view.setUsername(user.getUsername());
        view.setCreatedAt(user.getCreatedAt());
        view.setUpdatedAt(user.getUpdatedAt());
        List<Role> roles = roleMapper.listByUserId(user.getId());
        List<RoleOptionView> roleViews = new ArrayList<>();
        if (roles != null) {
            for (Role role : roles) {
                roleViews.add(roleAdminService.toOption(role));
            }
        }
        view.setRoles(roleViews);
        return view;
    }

    /**
     * 用提交上来的完整角色集合替换旧关联。
     * 先删后插。roleIds 为空时，这个用户修改后就不再属于任何角色。
     *
     * @param userId  用户主键
     * @param roleIds 新的角色 id
     */
    private void replaceRoles(Long userId, List<Long> roleIds) {
        userRoleMapper.deleteByUserId(userId);
        for (Long roleId : roleIds) {
            UserRole link = new UserRole();
            link.setUserId(userId);
            link.setRoleId(roleId);
            userRoleMapper.insert(link);
        }
    }

    /**
     * 如果目标用户当前是管理员，并且这次操作之后系统里将不再有任何管理员，就拒绝。
     * <p>
     * 三种会走到这里的情况：
     * 1. 删除一个管理员，而且系统里只剩他一个。
     * 2. 修改角色时，把最后一个管理员的 ADMIN 拿掉。
     * 3. 目标用户本来就不是管理员，直接放行。
     *
     * @param targetUserId 正在被改或被删的用户
     * @param newRoleIds   修改后的角色。删除场景传入空列表
     * @param deleting     true 表示删除用户，false 表示改角色
     */
    private void refuseIfLastAdminWouldDisappear(Long targetUserId, List<Long> newRoleIds, boolean deleting) {
        // 被操作的人本来就不是管理员，这次操作不会减少管理员人数。
        if (!userHasAdminRole(targetUserId)) {
            return;
        }
        // 修改后仍然挂着 ADMIN，管理员人数不变。
        boolean stillAdmin = !deleting && roleIdsContainAdmin(newRoleIds);
        if (stillAdmin) {
            return;
        }
        if (userMapper.countActiveAdmins() <= 1) {
            throw new BadRequestException("不能去掉最后一个管理员");
        }
    }

    /**
     * 判断某个用户当前是否挂着未删除的 ADMIN 角色。
     *
     * @param userId 用户主键
     * @return 挂着 ADMIN 时返回 true
     */
    private boolean userHasAdminRole(Long userId) {
        List<Role> roles = roleMapper.listByUserId(userId);
        if (roles == null) {
            return false;
        }
        for (Role role : roles) {
            if (RoleAdminService.BUILTIN_ADMIN.equals(role.getCode())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 判断这次提交的角色 id 里是否包含 ADMIN。
     * 用来决定「改完角色之后，这个人还是不是管理员」。
     *
     * @param roleIds 修改后的角色 id
     * @return 包含 ADMIN 时返回 true
     */
    private boolean roleIdsContainAdmin(List<Long> roleIds) {
        for (Long roleId : roleIds) {
            Role role = roleMapper.selectById(roleId);
            if (role != null && RoleAdminService.BUILTIN_ADMIN.equals(role.getCode())) {
                return true;
            }
        }
        return false;
    }
}
