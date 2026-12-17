-- =============================================================================
-- 登录测试账号。
-- 请在执行完 sql/user.sql 之后，用 Navicat 手动执行本文件。
-- 应用启动时不会自动插入，也不会替你跑这份 SQL。
--
-- 测试账号（本地学习用，不是生产账号）：
--   用户名：admin
--   明文密码：admin123
-- password 列存的是上面明文对应的 BCrypt 哈希，不是明文本身。
-- 登录时后端用 BCrypt 校验，不会把明文写进 Java 代码。
-- =============================================================================

USE mini_shop;

-- 已有同名未删除账号时不再插入，重复执行不会堆出多条 admin。
INSERT INTO `user` (username, password, deleted)
SELECT 'admin', '$2a$10$xoUjXBu4m.ZoR61GY/NiCOnkFp2ZispVLbId.6uWperQTcGmXGWJS', 0
WHERE NOT EXISTS (
  SELECT 1 FROM `user` WHERE username = 'admin' AND deleted = 0
);
