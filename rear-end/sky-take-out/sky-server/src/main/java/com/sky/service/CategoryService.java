package com.sky.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sky.entity.Category;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sky.vo.category.*;

import java.util.List;

/**
 * 分类服务接口
 * <p>
 * 提供菜品/套餐分类的增删改查、分页查询、状态管理等功能。
 * </p>
 */
public interface CategoryService extends IService<Category> {

    Page<CategoryPageVO> queryPage(CategoryQueryDTO queryDTO);

    CategoryDetailVO getDetailById(Long id);

    void saveCategory(CategorySaveDTO saveDTO);

    void updateCategory(CategorySaveDTO saveDTO);

    void deleteCategory(Long id);

    void toggleStatus(Long id, Integer status);

    List<CategorySimpleVO> getCategoryList(Integer type, Integer status);
}
