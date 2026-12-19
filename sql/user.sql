-- =============================================================================
-- 用户表建表脚本。
-- 请用 Navicat 打开本文件后手动执行。应用启动时不会自动建表，也不会自动执行这份 SQL。
--
-- 为什么单独一张 user 表：
-- 1. 登录只需要确认「这个人是谁」。角色通过 user_role 关联，不写在 user 表上。
-- 2. password 存 BCrypt 哈希，不存明文。登录时用 BCrypt 校验，不会把明文写回数据库。
-- 3. deleted 和分类、商品一样：0 正常，1 已删除。已删除账号不能登录。
-- =============================================================================

USE mini_shop;

CREATE TABLE IF NOT EXISTS `user` (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  username VARCHAR(50) NOT NULL COMMENT '登录名',
  password VARCHAR(100) NOT NULL COMMENT 'BCrypt 密码哈希，不存明文',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '0正常 1已删',
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='登录用户';
