package com.sky.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sky.entity.ShoppingCart;
import org.apache.ibatis.annotations.Mapper;

/**
 * 购物车 Mapper 接口
 * <p>
 * 提供 C 端用户购物车数据访问，继承 MyBatis-Plus BaseMapper 实现通用 CRUD。
 * </p>
 */
@Mapper
public interface ShoppingCartMapper extends BaseMapper<ShoppingCart> {
}
