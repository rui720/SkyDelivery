package com.sky.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sky.entity.DishFlavor;
import org.apache.ibatis.annotations.Mapper;

/**
 * 菜品口味 Mapper 接口
 * <p>
 * 提供菜品口味标签数据访问，继承 MyBatis-Plus BaseMapper 实现通用 CRUD。
 * </p>
 */
@Mapper
public interface DishFlavorMapper extends BaseMapper<DishFlavor> {
}
