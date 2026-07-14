package com.sky.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sky.entity.DishFlavorRelation;
import org.apache.ibatis.annotations.Mapper;

/**
 * 菜品-口味关联 Mapper 接口
 * <p>
 * 提供菜品与口味多对多关联关系的数据访问，继承 MyBatis-Plus BaseMapper 实现通用 CRUD。
 * </p>
 */
@Mapper
public interface DishFlavorRelationMapper extends BaseMapper<DishFlavorRelation> {
}