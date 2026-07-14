CREATE TABLE IF NOT EXISTS `review` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `order_id` BIGINT NOT NULL,
    `user_id` BIGINT NOT NULL,
    `dish_id` BIGINT DEFAULT NULL,
    `setmeal_id` BIGINT DEFAULT NULL,
    `rating` INT NOT NULL COMMENT '评分1-5',
    `content` VARCHAR(500) DEFAULT NULL COMMENT '评价内容',
    `images` VARCHAR(1000) DEFAULT NULL COMMENT '评价图片，逗号分隔',
    `reply` VARCHAR(500) DEFAULT NULL COMMENT '商家回复',
    `reply_time` DATETIME DEFAULT NULL COMMENT '回复时间',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_order_id` (`order_id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_dish_id` (`dish_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评价表';

CREATE TABLE IF NOT EXISTS `coupon` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(50) NOT NULL COMMENT '优惠券名称',
    `type` INT NOT NULL COMMENT '1满减 2折扣 3无门槛',
    `discount` DECIMAL(10,2) NOT NULL COMMENT '优惠金额/折扣率',
    `min_amount` DECIMAL(10,2) DEFAULT 0 COMMENT '最低消费金额',
    `total_count` INT NOT NULL COMMENT '发行总量',
    `remain_count` INT NOT NULL COMMENT '剩余数量',
    `per_limit` INT DEFAULT 1 COMMENT '每人限领数量',
    `start_time` DATETIME NOT NULL COMMENT '生效时间',
    `end_time` DATETIME NOT NULL COMMENT '失效时间',
    `status` INT DEFAULT 1 COMMENT '0下架 1上架',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='优惠券表';

CREATE TABLE IF NOT EXISTS `user_coupon` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL,
    `coupon_id` BIGINT NOT NULL,
    `status` INT DEFAULT 0 COMMENT '0未使用 1已使用 2已过期',
    `order_id` BIGINT DEFAULT NULL COMMENT '使用的订单ID',
    `use_time` DATETIME DEFAULT NULL COMMENT '使用时间',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_coupon_id` (`coupon_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户优惠券表';

CREATE TABLE IF NOT EXISTS `user_favorite` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL,
    `dish_id` BIGINT DEFAULT NULL,
    `setmeal_id` BIGINT DEFAULT NULL,
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户收藏表';

CREATE TABLE IF NOT EXISTS `notice` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `title` VARCHAR(100) NOT NULL COMMENT '公告标题',
    `content` TEXT NOT NULL COMMENT '公告内容',
    `type` INT DEFAULT 0 COMMENT '0系统公告 1活动公告',
    `status` INT DEFAULT 1 COMMENT '0下架 1上架',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公告表';

CREATE TABLE IF NOT EXISTS `rider_income` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `rider_id` BIGINT NOT NULL,
    `order_id` BIGINT NOT NULL,
    `amount` DECIMAL(10,2) NOT NULL COMMENT '收入金额',
    `type` INT DEFAULT 1 COMMENT '1配送收入 2奖励 3提现',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_rider_id` (`rider_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='骑手收入表';

CREATE TABLE IF NOT EXISTS `delivery_exception` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `order_id` BIGINT NOT NULL,
    `rider_id` BIGINT NOT NULL,
    `type` INT NOT NULL COMMENT '1交通意外 2商家出餐慢 3客户不在 4其他',
    `description` VARCHAR(500) DEFAULT NULL COMMENT '异常描述',
    `images` VARCHAR(1000) DEFAULT NULL COMMENT '图片',
    `status` INT DEFAULT 0 COMMENT '0待处理 1已处理',
    `handle_result` VARCHAR(500) DEFAULT NULL COMMENT '处理结果',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `handle_time` DATETIME DEFAULT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_rider_id` (`rider_id`),
    KEY `idx_order_id` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='配送异常表';

ALTER TABLE `orders` ADD COLUMN `refund_status` INT DEFAULT NULL COMMENT '退款状态 0待审核 1已退款 2已拒绝' AFTER `rejection_reason`;
ALTER TABLE `orders` ADD COLUMN `refund_reason` VARCHAR(500) DEFAULT NULL COMMENT '退款原因' AFTER `refund_status`;
ALTER TABLE `orders` ADD COLUMN `refund_images` VARCHAR(2000) DEFAULT NULL COMMENT '退款凭证图片(逗号分隔)' AFTER `refund_reason`;
ALTER TABLE `orders` ADD COLUMN `payment_form` TEXT DEFAULT NULL COMMENT '支付表单HTML' AFTER `pickup_time`;
ALTER TABLE `orders` ADD COLUMN `pay_time` DATETIME DEFAULT NULL COMMENT '支付时间' AFTER `payment_form`;
ALTER TABLE `orders` ADD COLUMN `trade_no` VARCHAR(100) DEFAULT NULL COMMENT '交易号' AFTER `pay_time`;
