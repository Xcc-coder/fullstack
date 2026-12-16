-- =============================================================================
-- 简易商城库表备份脚本（项目内备份）。
-- 用户已在 Navicat 执行过同样的建库建表，这份文件只作对照和备份，启动应用时不会自动跑它。
--
-- 为什么现在放进项目：
-- 1. 下一步写分类、商品接口时，Java 实体要和这两张表的字段一一对应。
-- 2. 库排序规则必须是 utf8mb4_0900_ai_ci，和 application.yml 里的 connectionCollation 一致。
-- 3. 当前骨架故意不连 MySQL，所以即使用户还没开库，应用也能先启动做健康检查。
-- =============================================================================

-- 没有库就创建。字符集 utf8mb4 才能存完整的中文和 emoji。
-- COLLATE 必须是 utf8mb4_0900_ai_ci：这是 MySQL 8 的默认 Unicode 排序规则（0900），
-- 比较时不区分重音（ai），大小写不敏感（ci）。不要改成 utf8mb4_general_ci，否则和课程约定不一致。
CREATE DATABASE IF NOT EXISTS mini_shop
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

-- 后面的建表都在 mini_shop 这个库里执行。
USE mini_shop;

-- 商品分类表。一张表只描述「分类」这一类信息。
-- id 自增主键；name 分类名；created_at / updated_at 是通用时间字段；
-- deleted 为 0 表示正常，1 表示已删（软删除，先留着记录，下一步业务再按这个字段过滤）。
CREATE TABLE category (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  name VARCHAR(50) NOT NULL COMMENT '分类名',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '0正常 1已删',
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品分类';

-- 商品表。
-- category_id 指向分类，形成「一个分类下多个商品」的一对多。这里先建普通索引 idx_category_id，
-- 方便下一步按分类查商品；这一步还不写外键约束，避免学习阶段删数据时被约束卡住。
-- price 用 DECIMAL(10,2)，金额不要用 FLOAT。
-- status：1 上架，0 下架。stock 库存默认 0。
CREATE TABLE product (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  category_id BIGINT NOT NULL COMMENT '分类id',
  name VARCHAR(100) NOT NULL COMMENT '商品名',
  price DECIMAL(10,2) NOT NULL COMMENT '价格',
  stock INT NOT NULL DEFAULT 0 COMMENT '库存',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1上架 0下架',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '0正常 1已删',
  PRIMARY KEY (id),
  KEY idx_category_id (category_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品';
