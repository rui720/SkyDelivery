-- ============================================
-- 菜品/套餐库存管理 - 数据库迁移脚本
-- ============================================

-- 为菜品表添加库存字段（NULL 表示不限库存）
ALTER TABLE `dish` ADD COLUMN `stock` INT DEFAULT NULL COMMENT '库存数量（NULL表示不限）' AFTER `status`;

-- 为套餐表添加库存字段（NULL 表示不限库存）
ALTER TABLE `setmeal` ADD COLUMN `stock` INT DEFAULT NULL COMMENT '库存数量（NULL表示不限）' AFTER `status`;