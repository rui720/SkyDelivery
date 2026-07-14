package com.sky.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sky.entity.OrderDetail;
import org.apache.ibatis.annotations.Mapper;

/**
 * 订单明细 Mapper 接口
 * <p>
 * 提供订单商品明细数据访问，继承 MyBatis-Plus BaseMapper 实现通用 CRUD。
 * </p>
 */
@Mapper
public interface OrderDetailMapper extends BaseMapper<OrderDetail> {
}