package com.sky.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sky.entity.Dish;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sky.vo.dish.*;

import java.util.List;

/**
 * 菜品服务接口
 * <p>
 * 提供菜品的增删改查、分页查询、上下架管理、菜品搜索等功能。
 * </p>
 */
public interface DishService extends IService<Dish> {

    Page<DishPageVO> queryPage(DishQueryDTO queryDTO);

    DishDetailVO getDetailById(Long id);

    void saveDish(DishSaveDTO saveDTO);

    void updateDish(DishSaveDTO saveDTO);

    void deleteDish(Long id);

    void deleteDish(Long id, boolean force);

    void toggleStatus(Long id, Integer status);

    List<DishSimpleVO> searchDish(String name, Integer status, Long categoryId);
}
