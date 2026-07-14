package com.sky.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sky.entity.Notice;
import org.apache.ibatis.annotations.Mapper;

/**
 * 公告 Mapper 接口
 * <p>
 * 提供系统公告数据访问，继承 MyBatis-Plus BaseMapper 实现通用 CRUD。
 * </p>
 */
@Mapper
public interface NoticeMapper extends BaseMapper<Notice> {
}
