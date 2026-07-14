package com.sky.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sky.entity.UserFavorite;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户收藏 Mapper 接口
 * <p>
 * 提供用户收藏菜品/套餐数据访问，继承 MyBatis-Plus BaseMapper 实现通用 CRUD。
 * </p>
 */
@Mapper
public interface UserFavoriteMapper extends BaseMapper<UserFavorite> {
}
