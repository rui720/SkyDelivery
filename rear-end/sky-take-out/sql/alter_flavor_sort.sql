-- 口味字典表添加排序字段
ALTER TABLE dish_flavor
    ADD COLUMN `sort` int DEFAULT 0 COMMENT '排序字段' AFTER `value`;

-- 已有数据按 id 排序填充 sort 值
SET @row_num = 0;
UPDATE dish_flavor SET sort = (@row_num := @row_num + 1) ORDER BY id ASC;