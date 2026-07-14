package com.sky.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sky.entity.SetmealDish;
import org.apache.ibatis.annotations.Mapper;

/**
 * 套餐-菜品关联 Mapper 接口
 * <p>
 * 提供套餐与菜品关联关系数据访问，继承 MyBatis-Plus BaseMapper 实现通用 CRUD。
 * </p>
 */
@Mapper
public interface SetmealDishMapper extends BaseMapper<SetmealDish> {
}
