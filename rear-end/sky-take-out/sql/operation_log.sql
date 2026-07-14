-- ============================================
-- 操作日志表
-- ============================================
CREATE TABLE IF NOT EXISTS `operation_log` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `operation` VARCHAR(100) NOT NULL COMMENT '操作名称',
    `module` VARCHAR(50) DEFAULT '' COMMENT '模块名称',
    `type` VARCHAR(20) DEFAULT '' COMMENT '操作类型 CREATE/UPDATE/DELETE/QUERY/OTHER',
    `class_name` VARCHAR(200) DEFAULT '' COMMENT '类名',
    `method_name` VARCHAR(100) DEFAULT '' COMMENT '方法名',
    `params` VARCHAR(2000) DEFAULT '' COMMENT '请求参数(脱敏后)',
    `ip` VARCHAR(50) DEFAULT '' COMMENT '请求IP',
    `uri` VARCHAR(200) DEFAULT '' COMMENT '请求URI',
    `duration` BIGINT DEFAULT 0 COMMENT '耗时(ms)',
    `status` INT DEFAULT 1 COMMENT '状态 1成功 0失败',
    `error_msg` VARCHAR(500) DEFAULT NULL COMMENT '错误信息',
    `operator_id` BIGINT DEFAULT NULL COMMENT '操作人ID',
    `operator_name` VARCHAR(50) DEFAULT '' COMMENT '操作人名称',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (`id`),
    KEY `idx_module` (`module`),
    KEY `idx_type` (`type`),
    KEY `idx_operation` (`operation`),
    KEY `idx_create_time` (`create_time`),
    KEY `idx_operator_id` (`operator_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志表';