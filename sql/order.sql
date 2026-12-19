-- =============================================================================
-- 订单表建表脚本。
-- 请用 Navicat 打开本文件后手动执行。应用启动时不会自动建表，也不会自动执行这份 SQL。
-- 请先确保已经有 mini_shop 库，以及 category、product、user 表。
--
-- 为什么要两张表：
-- 1. shop_order 记「这一笔订单」：谁买的、总金额、当前状态。
-- 2. order_item 记「这一笔里买了哪些商品、各买几件」。
--    一笔订单可以有多行商品，这是一对多。
-- 3. 明细里保存下单当时的商品名和价格。商品以后改名、改价，历史订单仍能对上当时的成交信息。
-- 4. 表名不用 order：ORDER 是 SQL 关键字，到处要加反引号，容易写错。
--
-- 订单状态：10 待支付，40 已取消。支付、发货后面再做，20、30 先留空。
-- 已有库不必改表。status 本来就是 TINYINT，取消时把 10 更新成 40 即可。
-- deleted：0 正常，1 已删。这一步下单不会把订单删掉，字段先和其它业务表保持一致。
-- 排序规则必须是 utf8mb4_0900_ai_ci，和库、连接配置保持一致。
-- 这一步不建外键。学习阶段删数据时不会被约束卡住；关联关系靠 user_id、order_id、product_id。
-- =============================================================================

USE mini_shop;

-- 订单主表。一次成功的「提交订单」插入一行。
CREATE TABLE IF NOT EXISTS `shop_order` (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  order_no VARCHAR(40) NOT NULL COMMENT '订单号，给人看、也用来对账，全局唯一',
  user_id BIGINT NOT NULL COMMENT '下单用户 id，对应 user.id',
  total_amount DECIMAL(10,2) NOT NULL COMMENT '订单总金额，等于各明细小计之和',
  total_quantity INT NOT NULL COMMENT '订单总件数，等于各明细数量之和',
  status TINYINT NOT NULL DEFAULT 10 COMMENT '10待支付 40已取消',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '0正常 1已删',
  PRIMARY KEY (id),
  UNIQUE KEY uk_shop_order_no (order_no),
  KEY idx_shop_order_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单主表';

-- 订单明细。一笔订单对应多行。
-- product_name / product_price 是下单快照，不是每次打开订单再去商品表现查。
CREATE TABLE IF NOT EXISTS `order_item` (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  order_id BIGINT NOT NULL COMMENT '所属订单 id，对应 shop_order.id',
  product_id BIGINT NOT NULL COMMENT '商品 id，对应 product.id',
  product_name VARCHAR(100) NOT NULL COMMENT '下单时的商品名快照',
  product_price DECIMAL(10,2) NOT NULL COMMENT '下单时的单价快照',
  quantity INT NOT NULL COMMENT '购买数量',
  amount DECIMAL(10,2) NOT NULL COMMENT '小计：单价 × 数量',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_order_item_order_id (order_id),
  KEY idx_order_item_product_id (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单明细';
