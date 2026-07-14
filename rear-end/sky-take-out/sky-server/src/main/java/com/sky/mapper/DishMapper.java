package com.sky.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sky.entity.Dish;
import com.sky.entity.DishFlavor;
import com.sky.vo.dish.DishPageVO;
import com.sky.vo.dish.DishSimpleVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 菜品 Mapper 接口
 * <p>
 * 提供菜品及口味数据访问，包含分页查询、详情查询、菜品搜索、
 * 菜品去重校验及扣减/恢复库存等操作。
 * </p>
 */
@Mapper
public interface DishMapper extends BaseMapper<Dish> {

    Page<DishPageVO> queryPage(Page<?> page, @Param("name") String name, @Param("categoryId") Long categoryId, @Param("status") Integer status);

    DishPageVO selectDetailById(@Param("id") Long id);

    List<DishSimpleVO> searchDish(@Param("name") String name, @Param("status") Integer status, @Param("categoryId") Long categoryId);

    List<String> selectFlavorsByDishId(@Param("dishId") Long dishId);

    DishFlavor selectFlavorByName(@Param("name") String name);

    int insertFlavorRecord(DishFlavor flavor);

    @Update("UPDATE dish SET stock = stock - #{quantity} WHERE id = #{id} AND (stock IS NOT NULL AND stock >= #{quantity})")
    int deductStock(@Param("id") Long id, @Param("quantity") Integer quantity);

    @Update("UPDATE dish SET stock = stock + #{quantity} WHERE id = #{id} AND stock IS NOT NULL")
    int restoreStock(@Param("id") Long id, @Param("quantity") Integer quantity);

    int countByNameExcludeId(@Param("name") String name, @Param("excludeId") Long excludeId);

    int deleteFlavorsByDishId(@Param("dishId") Long dishId);

    int insertFlavorRelation(@Param("dishId") Long dishId, @Param("flavorId") Long flavorId);
}