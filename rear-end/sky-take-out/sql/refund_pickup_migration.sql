-- 退款功能新增字段
-- 为 orders 表添加退款类型和退款取货状态字段

ALTER TABLE `orders`
  ADD COLUMN `refund_type` TINYINT DEFAULT NULL COMMENT '退款类型：0-仅退款 1-退款+退货（骑手上门取货）' AFTER `refund_images`,
  ADD COLUMN `refund_pickup_status` TINYINT DEFAULT NULL COMMENT '退款取货状态：0-待骑手接单 1-骑手已接单 2-骑手已取货 3-商家确认收货' AFTER `refund_type`,
  ADD COLUMN `refund_pickup_rider_id` BIGINT DEFAULT NULL COMMENT '退款取货骑手ID' AFTER `refund_pickup_status`,
  ADD COLUMN `refund_completed_time` DATETIME DEFAULT NULL COMMENT '退款完成时间（实际退款到账时间）' AFTER `refund_pickup_rider_id`,
  ADD COLUMN `refund_reply` VARCHAR(500) DEFAULT NULL COMMENT '商家对退款申请的回复反馈' AFTER `refund_completed_time`;

ALTER TABLE `orders`
  ADD COLUMN `dishes_amount` DECIMAL(10,2) DEFAULT NULL COMMENT '商品总金额（不含配送费）' AFTER `amount`,
  ADD COLUMN `delivery_fee` DECIMAL(10,2) DEFAULT NULL COMMENT '配送费' AFTER `dishes_amount`,
  ADD COLUMN `discount_amount` DECIMAL(10,2) DEFAULT NULL COMMENT '优惠金额' AFTER `delivery_fee`,
  ADD COLUMN `user_coupon_id` BIGINT DEFAULT NULL COMMENT '使用的优惠券ID' AFTER `discount_amount`;
