package com.sky.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sky.entity.Setmeal;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 套餐 Mapper 接口
 * <p>
 * 提供套餐数据访问，包含名称去重校验及库存扣减/恢复操作。
 * </p>
 */
@Mapper
public interface SetmealMapper extends BaseMapper<Setmeal> {

    @Select("SELECT COUNT(*) FROM setmeal WHERE name = #{name} AND id != #{excludeId}")
    int countByNameExcludeId(@Param("name") String name, @Param("excludeId") Long excludeId);

    @Update("UPDATE setmeal SET stock = stock - #{quantity} WHERE id = #{id} AND (stock IS NOT NULL AND stock >= #{quantity})")
    int deductStock(@Param("id") Long id, @Param("quantity") Integer quantity);

    @Update("UPDATE setmeal SET stock = stock + #{quantity} WHERE id = #{id} AND stock IS NOT NULL")
    int restoreStock(@Param("id") Long id, @Param("quantity") Integer quantity);
}
