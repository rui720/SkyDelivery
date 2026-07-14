-- 骑手表（如果不存在则创建）
-- 骑手为正式员工，由管理员在管理端创建账号，使用用户名+密码登录
CREATE TABLE IF NOT EXISTS `rider` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username` varchar(50) NOT NULL COMMENT '用户名',
  `password` varchar(100) NOT NULL COMMENT '密码(BCrypt加密)',
  `name` varchar(50) DEFAULT NULL COMMENT '姓名',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号',
  `sex` varchar(5) DEFAULT NULL COMMENT '性别',
  `id_number` varchar(20) DEFAULT NULL COMMENT '身份证号',
  `avatar` varchar(255) DEFAULT NULL COMMENT '头像路径',
  `status` int DEFAULT 0 COMMENT '状态 0离线 1在线 2配送中',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='骑手';

-- 兼容已有表的迁移脚本（逐步迁移，保留数据）
-- 1. 添加 username 字段（如果不存在）
SET @dbname = DATABASE();
SET @tablename = 'rider';

SET @columnname = 'username';
SET @preparedStatement = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND COLUMN_NAME = @columnname) > 0,
  'SELECT 1',
  'ALTER TABLE `rider` ADD COLUMN `username` varchar(50) DEFAULT NULL COMMENT ''用户名'' AFTER `id`'
));
PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

-- 2. 为已有记录的 username 设置默认值（phone 作为后备用户名）
UPDATE `rider` SET `username` = `phone` WHERE `username` IS NULL AND `phone` IS NOT NULL;

-- 3. 添加 password 字段（如果不存在）
SET @columnname = 'password';
SET @preparedStatement = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND COLUMN_NAME = @columnname) > 0,
  'SELECT 1',
  'ALTER TABLE `rider` ADD COLUMN `password` varchar(100) DEFAULT NULL COMMENT ''密码(BCrypt加密)'''
));
PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

-- 4. 设置 username 为 NOT NULL 并添加唯一索引
-- （需要确保所有行的 username 都不为 NULL 后才能执行）
-- ALTER TABLE `rider` MODIFY COLUMN `username` varchar(50) NOT NULL COMMENT '用户名';
-- ALTER TABLE `rider` ADD UNIQUE KEY `uk_username` (`username`);

-- 默认管理员账号由应用启动时自动创建（AuthController.initDefaultAdmin），
-- 使用 BCrypt 加密密码，无需在此处插入

-- 检查 orders 表是否已有骑手相关字段，如果没有则添加
-- delivery_status: 配送状态 0待配送 1配送中 2已送达
-- rider_id: 骑手ID
-- estimated_delivery_time: 预计送达时间
-- actual_delivery_time: 实际送达时间
-- pickup_time: 取餐时间

SET @dbname = DATABASE();
SET @tablename = 'orders';

-- 添加 delivery_status 字段
SET @columnname = 'delivery_status';
SET @preparedStatement = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND COLUMN_NAME = @columnname) > 0,
  'SELECT 1',
  'ALTER TABLE `orders` ADD COLUMN `delivery_status` int DEFAULT 0 COMMENT ''配送状态 0待配送 1配送中 2已送达'''
));
PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

-- 添加 rider_id 字段
SET @columnname = 'rider_id';
SET @preparedStatement = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND COLUMN_NAME = @columnname) > 0,
  'SELECT 1',
  'ALTER TABLE `orders` ADD COLUMN `rider_id` bigint DEFAULT NULL COMMENT ''骑手ID'''
));
PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

-- 添加 estimated_delivery_time 字段
SET @columnname = 'estimated_delivery_time';
SET @preparedStatement = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND COLUMN_NAME = @columnname) > 0,
  'SELECT 1',
  'ALTER TABLE `orders` ADD COLUMN `estimated_delivery_time` datetime DEFAULT NULL COMMENT ''预计送达时间'''
));
PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

-- 添加 actual_delivery_time 字段
SET @columnname = 'actual_delivery_time';
SET @preparedStatement = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND COLUMN_NAME = @columnname) > 0,
  'SELECT 1',
  'ALTER TABLE `orders` ADD COLUMN `actual_delivery_time` datetime DEFAULT NULL COMMENT ''实际送达时间'''
));
PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

-- 添加 pickup_time 字段
SET @columnname = 'pickup_time';
SET @preparedStatement = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND COLUMN_NAME = @columnname) > 0,
  'SELECT 1',
  'ALTER TABLE `orders` ADD COLUMN `pickup_time` datetime DEFAULT NULL COMMENT ''取餐时间'''
));
PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;
