-- =============================================================================
-- 分类测试数据。只在 category 表还是空的时候插入，方便第一次验收 GET /api/categories。
-- 启动应用时不会自动执行这份脚本；需要在 Navicat 或 mysql 客户端里手动跑。
--
-- 为什么准备两行：
-- 1. 接口要返回未删除分类。插入 deleted = 0 的「数码电器」「食品饮料」，列表里应该能看到它们。
-- 2. 不插入已删除数据，避免第一次验收时看不懂 deleted 字段。以后验证过滤时，再单独把某行改成 deleted = 1。
-- =============================================================================

USE mini_shop;

-- 表是空的才插入，重复执行不会堆出一堆同名分类。
-- created_at / updated_at 不手写，交给表上的 CURRENT_TIMESTAMP。
-- 应用连接已经把会话时区设成 Asia/Shanghai，插入后的时间应接近你电脑的本地时间。
INSERT INTO category (name, deleted)
SELECT '数码电器', 0
WHERE NOT EXISTS (SELECT 1 FROM category);

INSERT INTO category (name, deleted)
SELECT '食品饮料', 0
WHERE NOT EXISTS (SELECT 1 FROM category WHERE name = '食品饮料');
