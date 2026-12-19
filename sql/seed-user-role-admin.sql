-- =============================================================================
-- 用户 / 角色管理所需的权限点。
-- 请用 Navicat 打开本文件后手动执行。应用启动时不会自动执行这份 SQL。
--
-- 请先确保已经执行过：
--   sql/user.sql
--   sql/seed-user.sql
--   sql/rbac.sql
--   sql/seed-rbac.sql
--
-- 这一步要学会的事情：
-- 1. 后台管理接口也要挂权限。只登录不够，viewer 调用户列表应得到 403。
-- 2. 权限编码仍然是「资源:动作」，和 Controller 上的 @RequirePermission 保持一致。
-- 3. 管理员角色要重新挂上全部未删除权限。只插入 permission 行、不写 role_permission，
--    admin 登录后仍然看不到「用户」「角色」菜单。
-- 4. 只读访客不要挂这些权限。用 viewer 登录后，顶栏不应出现用户、角色入口。
--
-- 本文件可以重复执行，不会堆出重复行。
-- 执行成功后，请用 admin 重新登录，或刷新页面让 /api/auth/me 重新拉取权限。
-- =============================================================================

USE mini_shop;

-- ---------------------------------------------------------------------------
-- 用户管理权限
-- ---------------------------------------------------------------------------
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

-- ---------------------------------------------------------------------------
-- 角色管理权限
-- ---------------------------------------------------------------------------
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

-- 给角色勾选权限时，页面要先列出全部权限点。
INSERT INTO `permission` (code, name, deleted)
SELECT 'permission:list', '查看权限列表', 0
WHERE NOT EXISTS (SELECT 1 FROM `permission` WHERE code = 'permission:list' AND deleted = 0);

-- ---------------------------------------------------------------------------
-- 管理员拥有全部未删除权限。
-- 这里再次 CROSS JOIN，是为了把刚插入的用户 / 角色权限也挂到 ADMIN 上。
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
