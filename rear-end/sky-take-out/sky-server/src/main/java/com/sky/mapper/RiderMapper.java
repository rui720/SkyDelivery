package com.sky.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sky.entity.Rider;
import org.apache.ibatis.annotations.Mapper;

/**
 * 骑手 Mapper 接口
 * <p>
 * 提供骑手基础数据访问，继承 MyBatis-Plus BaseMapper 实现通用 CRUD。
 * </p>
 */
@Mapper
public interface RiderMapper extends BaseMapper<Rider> {
}
