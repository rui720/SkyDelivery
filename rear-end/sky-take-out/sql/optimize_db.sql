-- ============================================
-- 苍穹外卖 —— 数据库优化脚本
-- 修复注释缺失、补充索引、统一字段说明
-- ============================================

-- ==================== 1. 补充字段注释 ====================

-- 1.1 orders 表补充状态字段注释
ALTER TABLE `orders`
  MODIFY COLUMN `status` INT DEFAULT '1' COMMENT '订单状态：1-待接单 2-备餐中 3-待取餐 4-派送中 5-已完成 6-已取消' AFTER `pay_method`,
  MODIFY COLUMN `pay_method` INT DEFAULT NULL COMMENT '支付方式：1-微信支付 2-支付宝支付' AFTER `checkout_time`;

-- 1.2 notice 表补充注释
ALTER TABLE `notice`
  MODIFY COLUMN `type` INT DEFAULT '0' COMMENT '公告类型：0-系统公告 1-活动公告' AFTER `content`,
  MODIFY COLUMN `status` INT DEFAULT '1' COMMENT '状态：0-下架 1-上架' AFTER `type`;

-- 1.3 rider_income 表补充注释
ALTER TABLE `rider_income`
  MODIFY COLUMN `type` INT DEFAULT '1' COMMENT '收入类型：1-配送收入 2-奖励 3-提现' AFTER `amount`;

-- 1.4 delivery_exception 表补充注释
ALTER TABLE `delivery_exception`
  MODIFY COLUMN `type` INT NOT NULL COMMENT '异常类型：1-交通意外 2-商家出餐慢 3-客户不在 4-其他' AFTER `rider_id`,
  MODIFY COLUMN `status` INT DEFAULT '0' COMMENT '处理状态：0-待处理 1-已处理' AFTER `images`;

-- 1.5 employee.role 补充角色 2 的说明
ALTER TABLE `employee`
  MODIFY COLUMN `role` TINYINT DEFAULT '1' COMMENT '角色：0-超级管理员 1-普通管理员 2-订单查看员' AFTER `status`;

-- 1.6 coupon.type 统一注释（确认当前使用 0/1 模式）
ALTER TABLE `coupon`
  MODIFY COLUMN `type` INT NOT NULL COMMENT '优惠券类型：0-满减券 1-折扣券' AFTER `name`;

-- 1.7 user_coupon.status 补充注释（已有但补全取值范围）
ALTER TABLE `user_coupon`
  MODIFY COLUMN `status` INT DEFAULT '0' COMMENT '使用状态：0-未使用 1-已使用 2-已过期' AFTER `coupon_id`;

-- ==================== 2. 补充常用查询索引 ====================

-- 2.1 orders 表查询频繁的字段加索引
ALTER TABLE `orders`
  ADD INDEX `idx_status` (`status`) COMMENT '订单状态查询索引',
  ADD INDEX `idx_refund_status` (`refund_status`) COMMENT '退款状态查询索引',
  ADD INDEX `idx_order_time` (`order_time`) COMMENT '下单时间排序索引';

-- 2.2 setmeal 表分类查询索引
ALTER TABLE `setmeal`
  ADD INDEX `idx_status` (`status`) COMMENT '套餐状态查询索引';

-- 2.3 review 表按评分查询索引（管理端查差评用）
ALTER TABLE `review`
  ADD INDEX `idx_rating` (`rating`) COMMENT '评分查询索引（用于差排排行）';
