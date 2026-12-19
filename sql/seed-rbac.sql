-- =============================================================================
-- 角色、权限和测试账号的种子数据。
-- 请按这个顺序在 Navicat 手动执行，应用启动时不会自动插入：
--   1. sql/user.sql
--   2. sql/seed-user.sql          （已有 admin）
--   3. sql/rbac.sql               （建角色权限表）
--   4. sql/seed-rbac.sql          （本文件）
--
-- 两个测试账号，方便对照权限差异。都是本地学习用，不是生产账号：
--   admin  / admin123   角色 ADMIN   分类和商品的查看、新增、修改、删除都可以
--   viewer / viewer123  角色 VIEWER  只能看列表和详情，没有新增、修改、删除
--
-- viewer 的 password 存的是 viewer123 对应的 BCrypt 哈希，不是明文。
-- 登录时后端用 BCrypt 校验，不会把明文写进 Java 代码。
-- 重复执行本文件不会堆出重复行。
-- =============================================================================

USE mini_shop;

-- ---------------------------------------------------------------------------
-- 角色
-- ---------------------------------------------------------------------------
INSERT INTO `role` (code, name, deleted)
SELECT 'ADMIN', '管理员', 0
WHERE NOT EXISTS (
  SELECT 1 FROM `role` WHERE code = 'ADMIN' AND deleted = 0
);

INSERT INTO `role` (code, name, deleted)
SELECT 'VIEWER', '只读访客', 0
WHERE NOT EXISTS (
  SELECT 1 FROM `role` WHERE code = 'VIEWER' AND deleted = 0
);

-- ---------------------------------------------------------------------------
-- 权限点。读、写都挂权限，方便对照：只读角色能看，不能改。
-- 编码约定：资源:动作。后端注解和前端按钮都用同一套编码。
-- ---------------------------------------------------------------------------
INSERT INTO `permission` (code, name, deleted)
SELECT 'category:list', '查看分类列表', 0
WHERE NOT EXISTS (SELECT 1 FROM `permission` WHERE code = 'category:list' AND deleted = 0);

INSERT INTO `permission` (code, name, deleted)
SELECT 'category:get', '查看分类详情', 0
WHERE NOT EXISTS (SELECT 1 FROM `permission` WHERE code = 'category:get' AND deleted = 0);

INSERT INTO `permission` (code, name, deleted)
SELECT 'category:create', '新增分类', 0
WHERE NOT EXISTS (SELECT 1 FROM `permission` WHERE code = 'category:create' AND deleted = 0);

INSERT INTO `permission` (code, name, deleted)
SELECT 'category:update', '修改分类', 0
WHERE NOT EXISTS (SELECT 1 FROM `permission` WHERE code = 'category:update' AND deleted = 0);

INSERT INTO `permission` (code, name, deleted)
SELECT 'category:delete', '删除分类', 0
WHERE NOT EXISTS (SELECT 1 FROM `permission` WHERE code = 'category:delete' AND deleted = 0);

INSERT INTO `permission` (code, name, deleted)
SELECT 'product:list', '查看商品列表', 0
WHERE NOT EXISTS (SELECT 1 FROM `permission` WHERE code = 'product:list' AND deleted = 0);

INSERT INTO `permission` (code, name, deleted)
SELECT 'product:get', '查看商品详情', 0
WHERE NOT EXISTS (SELECT 1 FROM `permission` WHERE code = 'product:get' AND deleted = 0);

INSERT INTO `permission` (code, name, deleted)
SELECT 'product:create', '新增商品', 0
WHERE NOT EXISTS (SELECT 1 FROM `permission` WHERE code = 'product:create' AND deleted = 0);

INSERT INTO `permission` (code, name, deleted)
SELECT 'product:update', '修改商品', 0
WHERE NOT EXISTS (SELECT 1 FROM `permission` WHERE code = 'product:update' AND deleted = 0);

INSERT INTO `permission` (code, name, deleted)
SELECT 'product:delete', '删除商品', 0
WHERE NOT EXISTS (SELECT 1 FROM `permission` WHERE code = 'product:delete' AND deleted = 0);

-- 用户、角色管理。只读访客不会挂这些权限。
-- 已经执行过旧版 seed-rbac.sql 的库，请另外执行 sql/seed-user-role-admin.sql。
INSERT INTO `permission` (code, name, deleted)
SELECT 'user:list', '查看用户列表', 0
WHERE NOT EXISTS (SELECT 1 FROM `permission` WHERE code = 'user:list' AND deleted = 0);

INSERT INTO `permission` (code, name, deleted)
SELECT 'user:get', '查看用户详情', 0
WHERE NOT EXISTS (SELECT 1 FROM `permission` WHERE code = 'user:get' AND deleted = 0);

INSERT INTO `permission` (code, name, deleted)
SELECT 'user:create', '新增用户', 0
WHERE NOT EXISTS (SELECT 1 FROM `permission` WHERE code = 'user:create' AND deleted = 0);

INSERT INTO `permission` (code, name, deleted)
SELECT 'user:update', '修改用户', 0
WHERE NOT EXISTS (SELECT 1 FROM `permission` WHERE code = 'user:update' AND deleted = 0);

INSERT INTO `permission` (code, name, deleted)
SELECT 'user:delete', '删除用户', 0
WHERE NOT EXISTS (SELECT 1 FROM `permission` WHERE code = 'user:delete' AND deleted = 0);

INSERT INTO `permission` (code, name, deleted)
SELECT 'role:list', '查看角色列表', 0
WHERE NOT EXISTS (SELECT 1 FROM `permission` WHERE code = 'role:list' AND deleted = 0);

INSERT INTO `permission` (code, name, deleted)
SELECT 'role:get', '查看角色详情', 0
WHERE NOT EXISTS (SELECT 1 FROM `permission` WHERE code = 'role:get' AND deleted = 0);

INSERT INTO `permission` (code, name, deleted)
SELECT 'role:create', '新增角色', 0
WHERE NOT EXISTS (SELECT 1 FROM `permission` WHERE code = 'role:create' AND deleted = 0);

INSERT INTO `permission` (code, name, deleted)
SELECT 'role:update', '修改角色', 0
WHERE NOT EXISTS (SELECT 1 FROM `permission` WHERE code = 'role:update' AND deleted = 0);

INSERT INTO `permission` (code, name, deleted)
SELECT 'role:delete', '删除角色', 0
WHERE NOT EXISTS (SELECT 1 FROM `permission` WHERE code = 'role:delete' AND deleted = 0);

INSERT INTO `permission` (code, name, deleted)
SELECT 'permission:list', '查看权限列表', 0
WHERE NOT EXISTS (SELECT 1 FROM `permission` WHERE code = 'permission:list' AND deleted = 0);

-- ---------------------------------------------------------------------------
-- 管理员拥有全部未删除权限。
-- ---------------------------------------------------------------------------
INSERT INTO `role_permission` (role_id, permission_id)
SELECT r.id, p.id
FROM `role` r
CROSS JOIN `permission` p
WHERE r.code = 'ADMIN' AND r.deleted = 0
  AND p.deleted = 0
  AND NOT EXISTS (
    SELECT 1 FROM `role_permission` rp
    WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );

-- ---------------------------------------------------------------------------
-- 只读访客只有列表和详情，没有新增、修改、删除。
-- ---------------------------------------------------------------------------
INSERT INTO `role_permission` (role_id, permission_id)
SELECT r.id, p.id
FROM `role` r
INNER JOIN `permission` p ON p.code IN (
  'category:list',
  'category:get',
  'product:list',
  'product:get'
)
WHERE r.code = 'VIEWER' AND r.deleted = 0
  AND p.deleted = 0
  AND NOT EXISTS (
    SELECT 1 FROM `role_permission` rp
    WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );

-- ---------------------------------------------------------------------------
-- 只读账号。已有同名未删除账号时不再插入。
-- ---------------------------------------------------------------------------
INSERT INTO `user` (username, password, deleted)
SELECT 'viewer', '$2b$10$BthuJlJmhuEEi0Nmr2itcOGi3xdeS0sF27PJB8uU0WxPAEZ2aIin2', 0
WHERE NOT EXISTS (
  SELECT 1 FROM `user` WHERE username = 'viewer' AND deleted = 0
);

-- ---------------------------------------------------------------------------
-- 把 admin 挂到管理员角色，把 viewer 挂到只读角色。
-- 如果还没执行 seed-user.sql，admin 这一行会插不进去，执行完账号脚本后再跑本文件即可。
-- ---------------------------------------------------------------------------
INSERT INTO `user_role` (user_id, role_id)
SELECT u.id, r.id
FROM `user` u
INNER JOIN `role` r ON r.code = 'ADMIN' AND r.deleted = 0
WHERE u.username = 'admin' AND u.deleted = 0
  AND NOT EXISTS (
    SELECT 1 FROM `user_role` ur WHERE ur.user_id = u.id AND ur.role_id = r.id
  );

INSERT INTO `user_role` (user_id, role_id)
SELECT u.id, r.id
FROM `user` u
INNER JOIN `role` r ON r.code = 'VIEWER' AND r.deleted = 0
WHERE u.username = 'viewer' AND u.deleted = 0
  AND NOT EXISTS (
    SELECT 1 FROM `user_role` ur WHERE ur.user_id = u.id AND ur.role_id = r.id
  );
