package com.sky.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sky.entity.RiderIncome;
import org.apache.ibatis.annotations.Mapper;

/**
 * 骑手收入 Mapper 接口
 * <p>
 * 提供骑手收入明细数据访问，继承 MyBatis-Plus BaseMapper 实现通用 CRUD。
 * </p>
 */
@Mapper
public interface RiderIncomeMapper extends BaseMapper<RiderIncome> {
}
