-- =============================================================================
-- 角色和权限建表脚本。
-- 请用 Navicat 打开本文件后手动执行。应用启动时不会自动建表，也不会自动执行这份 SQL。
-- 请先确保已经执行过 sql/user.sql：角色要挂到已有的登录用户上。
--
-- RBAC 是「基于角色的访问控制」：
-- 1. 用户不直接绑一堆权限，而是先属于某个角色。
-- 2. 角色再拥有若干权限。
-- 3. 改权限时改角色即可，不必给每个用户逐条改。
--
-- 本文件建四张表：
--   role              角色，例如管理员、只读访客
--   permission        权限点，例如 category:delete
--   user_role         用户和角色的多对多
--   role_permission   角色和权限的多对多
--
-- 排序规则必须是 utf8mb4_0900_ai_ci，和库、连接配置保持一致。
-- deleted：0 正常，1 已删除。已删除的角色、权限不再参与登录后的鉴权。
-- 用户、角色的后台维护接口见后续代码。已有库请再执行 sql/seed-user-role-admin.sql，
-- 给管理员补上 user:*、role:*、permission:list 这些权限。
-- =============================================================================

USE mini_shop;

CREATE TABLE IF NOT EXISTS `role` (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  code VARCHAR(50) NOT NULL COMMENT '角色编码，程序按这个判断，例如 ADMIN',
  name VARCHAR(50) NOT NULL COMMENT '给人看的角色名，例如 管理员',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '0正常 1已删',
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色';

CREATE TABLE IF NOT EXISTS `permission` (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  code VARCHAR(80) NOT NULL COMMENT '权限编码，例如 category:delete',
  name VARCHAR(80) NOT NULL COMMENT '给人看的权限名，例如 删除分类',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '0正常 1已删',
  PRIMARY KEY (id),
  UNIQUE KEY uk_permission_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='权限点';

-- 用户和角色：一个用户可以有多个角色，一个角色也可以给多个用户。
-- 这一步演示时每个测试账号只挂一个角色，表结构仍按多对多来建。
CREATE TABLE IF NOT EXISTS `user_role` (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id BIGINT NOT NULL COMMENT '用户 id，对应 user.id',
  role_id BIGINT NOT NULL COMMENT '角色 id，对应 role.id',
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_role (user_id, role_id),
  KEY idx_user_role_role_id (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户和角色的关联';

-- 角色和权限：管理员角色会挂上全部权限；只读角色只挂列表和详情。
CREATE TABLE IF NOT EXISTS `role_permission` (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  role_id BIGINT NOT NULL COMMENT '角色 id，对应 role.id',
  permission_id BIGINT NOT NULL COMMENT '权限 id，对应 permission.id',
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_permission (role_id, permission_id),
  KEY idx_role_permission_permission_id (permission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色和权限的关联';
