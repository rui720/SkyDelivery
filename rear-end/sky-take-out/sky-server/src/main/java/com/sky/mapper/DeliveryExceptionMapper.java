package com.sky.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sky.entity.DeliveryException;
import org.apache.ibatis.annotations.Mapper;

/**
 * 配送异常 Mapper 接口
 * <p>
 * 提供配送异常记录数据访问，继承 MyBatis-Plus BaseMapper 实现通用 CRUD。
 * </p>
 */
@Mapper
public interface DeliveryExceptionMapper extends BaseMapper<DeliveryException> {
}
