-- 修复 orders 表缺少字段的问题
-- 注意：请逐条执行以下 SQL 语句，或确保客户端支持多语句执行

ALTER TABLE `orders` ADD COLUMN `payment_form` TEXT DEFAULT NULL COMMENT '支付表单HTML' AFTER `pickup_time`;

ALTER TABLE `orders` ADD COLUMN `pay_time` DATETIME DEFAULT NULL COMMENT '支付时间' AFTER `payment_form`;

ALTER TABLE `orders` ADD COLUMN `trade_no` VARCHAR(100) DEFAULT NULL COMMENT '交易号' AFTER `pay_time`;
