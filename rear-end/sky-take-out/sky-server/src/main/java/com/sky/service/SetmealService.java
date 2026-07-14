package com.sky.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sky.entity.Setmeal;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sky.vo.setmeal.*;

/**
 * 套餐服务接口
 * <p>
 * 提供套餐的增删改查、分页查询、上下架管理等功能。
 * </p>
 */
public interface SetmealService extends IService<Setmeal> {

    Page<SetmealPageVO> queryPage(SetmealQueryDTO queryDTO);

    SetmealDetailVO getDetailById(Long id);

    void saveSetmeal(SetmealSaveDTO saveDTO);

    void updateSetmeal(SetmealSaveDTO saveDTO);

    void deleteSetmeal(Long id);

    void deleteSetmeal(Long id, boolean force);

    void toggleStatus(Long id, Integer status);
}
