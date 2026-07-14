package com.sky.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sky.entity.RiderLocation;
import org.apache.ibatis.annotations.Mapper;

/**
 * 骑手位置 Mapper 接口
 * <p>
 * 提供骑手实时位置记录数据访问，继承 MyBatis-Plus BaseMapper 实现通用 CRUD。
 * </p>
 */
@Mapper
public interface RiderLocationMapper extends BaseMapper<RiderLocation> {
}
