-- 优惠券相关表建表脚本
-- 执行该脚本前请确保已创建 sky_take_out 数据库
-- USE sky_take_out;

-- 创建优惠券表
CREATE TABLE IF NOT EXISTS `coupon` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(50) NOT NULL COMMENT '优惠券名称',
    `type` INT NOT NULL COMMENT '优惠券类型：0-满减券 1-折扣券',
    `discount` DECIMAL(10,2) NOT NULL COMMENT '优惠值（满减=金额，折扣=折扣率如8.5=85折）',
    `min_amount` DECIMAL(10,2) DEFAULT 0 COMMENT '最低消费金额',
    `total_count` INT NOT NULL COMMENT '发行总量',
    `remain_count` INT NOT NULL COMMENT '剩余数量',
    `per_limit` INT DEFAULT 1 COMMENT '每人限领数量',
    `start_time` DATETIME NOT NULL COMMENT '生效时间',
    `end_time` DATETIME NOT NULL COMMENT '失效时间',
    `status` INT DEFAULT 1 COMMENT '状态：0-禁用 1-启用',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='优惠券表';

-- 创建用户优惠券关联表
CREATE TABLE IF NOT EXISTS `user_coupon` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL,
    `coupon_id` BIGINT NOT NULL,
    `status` INT DEFAULT 0 COMMENT '状态：0-未使用 1-已使用 2-已过期',
    `order_id` BIGINT DEFAULT NULL COMMENT '使用的订单ID',
    `use_time` DATETIME DEFAULT NULL COMMENT '使用时间',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_coupon_id` (`coupon_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户优惠券表';

-- 插入测试数据（可选）
-- INSERT INTO `coupon` (`name`, `type`, `discount`, `min_amount`, `total_count`, `remain_count`, `per_limit`, `start_time`, `end_time`, `status`)
-- VALUES
-- ('新人专享满减券', 0, 10.00, 30.00, 1000, 1000, 1, NOW(), DATE_ADD(NOW(), INTERVAL 30 DAY), 1),
-- ('老客回馈8折券', 1, 8.00, 50.00, 500, 500, 1, NOW(), DATE_ADD(NOW(), INTERVAL 15 DAY), 1),
-- ('全场通用满减券', 0, 5.00, 20.00, 2000, 2000, 2, NOW(), DATE_ADD(NOW(), INTERVAL 7 DAY), 1);
