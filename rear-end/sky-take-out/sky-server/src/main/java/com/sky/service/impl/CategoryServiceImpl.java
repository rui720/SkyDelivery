package com.sky.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sky.entity.Category;
import com.sky.mapper.CategoryMapper;
import com.sky.service.CategoryService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sky.vo.category.*;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import com.sky.exception.BusinessException;

/**
 * 分类服务实现
 * <p>
 * 实现菜品/套餐分类的增删改查，包含名称唯一性校验、状态管理及分类列表查询。
 * </p>
 */
@Service
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category> implements CategoryService {

    @Autowired
    private CategoryMapper categoryMapper;

    @Override
    public Page<CategoryPageVO> queryPage(CategoryQueryDTO queryDTO) {
        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<>();

        if (StrUtil.isNotBlank(queryDTO.getName())) {
            wrapper.like(Category::getName, queryDTO.getName());
        }

        if (queryDTO.getType() != null) {
            wrapper.eq(Category::getType, queryDTO.getType());
        }

        if (queryDTO.getStatus() != null) {
            wrapper.eq(Category::getStatus, queryDTO.getStatus());
        }

        wrapper.orderByAsc(Category::getSort).orderByDesc(Category::getCreateTime);

        Page<Category> page = new Page<>(queryDTO.getPage(), queryDTO.getSize());
        page = this.page(page, wrapper);

        Page<CategoryPageVO> dtoPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        dtoPage.setRecords(page.getRecords().stream().map(cat -> {
            CategoryPageVO dto = new CategoryPageVO();
            BeanUtils.copyProperties(cat, dto);
            return dto;
        }).toList());

        return dtoPage;
    }

    @Override
    @Cacheable(value = "categoryDetail", key = "#id")
    public CategoryDetailVO getDetailById(Long id) {
        Category category = this.getById(id);
        if (category == null) {
            throw new BusinessException("分类不存在");
        }

        CategoryDetailVO dto = new CategoryDetailVO();
        BeanUtils.copyProperties(category, dto);
        return dto;
    }

    @Override
    @Transactional
    @CacheEvict(value = {"categoryDetail", "categoryList"}, allEntries = true)
    public void saveCategory(CategorySaveDTO saveDTO) {
        int count = categoryMapper.countByNameExcludeId(saveDTO.getName(), 0L);
        if (count > 0) {
            throw new BusinessException("分类名称已存在");
        }

        Category category = new Category();
        BeanUtils.copyProperties(saveDTO, category);

        if (category.getStatus() == null) {
            category.setStatus(1);
        }

        // 自动分配排序：同类别的最大 sort + 1，没有则从 1 开始
        if (category.getSort() == null) {
            Integer maxSort = this.lambdaQuery()
                    .eq(Category::getType, category.getType())
                    .orderByDesc(Category::getSort)
                    .last("LIMIT 1")
                    .oneOpt()
                    .map(Category::getSort)
                    .orElse(0);
            category.setSort(maxSort + 1);
        }

        this.save(category);
    }

    @Override
    @Transactional
    @CacheEvict(value = {"categoryDetail", "categoryList"}, allEntries = true)
    public void updateCategory(CategorySaveDTO saveDTO) {
        if (saveDTO.getId() == null) {
            throw new BusinessException("分类ID不能为空");
        }

        int count = categoryMapper.countByNameExcludeId(saveDTO.getName(), saveDTO.getId());
        if (count > 0) {
            throw new BusinessException("分类名称已存在");
        }

        Category category = this.getById(saveDTO.getId());
        if (category == null) {
            throw new BusinessException("分类不存在");
        }

        Integer oldSort = category.getSort();
        Integer newSort = saveDTO.getSort();

        // 处理排序变更：先移动其他分类，再更新当前分类
        if (newSort != null && !Objects.equals(newSort, oldSort)) {
            long total = this.lambdaQuery().eq(Category::getType, category.getType()).count();

            // clamp 到合法范围 [1, total]
            if (newSort < 1) newSort = 1;
            if (newSort > total) newSort = (int) total;

            if (!Objects.equals(newSort, oldSort)) {
                if (newSort < oldSort) {
                    // 向后移：将 [newSort, oldSort-1] 全部 +1
                    this.lambdaUpdate()
                            .eq(Category::getType, category.getType())
                            .ge(Category::getSort, newSort)
                            .lt(Category::getSort, oldSort)
                            .setIncrBy(Category::getSort, 1)
                            .update();
                } else {
                    // 向前移：将 (oldSort, newSort] 全部 -1
                    this.lambdaUpdate()
                            .eq(Category::getType, category.getType())
                            .gt(Category::getSort, oldSort)
                            .le(Category::getSort, newSort)
                            .setIncrBy(Category::getSort, -1)
                            .update();
                }
            }
        }

        // 复制字段并更新（sort 使用调整后的值）
        BeanUtils.copyProperties(saveDTO, category, "createTime", "createUser");
        if (newSort != null) {
            category.setSort(newSort);
        }
        this.updateById(category);
    }

    @Override
    @Transactional
    @CacheEvict(value = {"categoryDetail", "categoryList"}, allEntries = true)
    public void deleteCategory(Long id) {
        Category category = this.getById(id);
        if (category == null) {
            throw new BusinessException("删除失败，分类不存在");
        }

        Integer deletedSort = category.getSort();
        Integer type = category.getType();

        if (!this.removeById(id)) {
            throw new BusinessException("删除失败");
        }

        // 删除后将后面分类的 sort 前移填补空缺
        if (deletedSort != null) {
            this.lambdaUpdate()
                    .eq(Category::getType, type)
                    .gt(Category::getSort, deletedSort)
                    .setIncrBy(Category::getSort, -1)
                    .update();
        }
    }

    @Override
    @Transactional
    @CacheEvict(value = {"categoryDetail", "categoryList"}, allEntries = true)
    public void toggleStatus(Long id, Integer status) {
        Category category = new Category();
        category.setId(id);
        category.setStatus(status);
        if (!this.updateById(category)) {
            throw new BusinessException("状态切换失败");
        }
    }

    @Override
    @Cacheable(value = "categoryList", key = "#type + ':' + #status")
    public List<CategorySimpleVO> getCategoryList(Integer type, Integer status) {
        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<>();
        
        if (type != null) {
            wrapper.eq(Category::getType, type);
        }
        
        if (status != null) {
            wrapper.eq(Category::getStatus, status);
        }
        
        wrapper.orderByAsc(Category::getSort).orderByDesc(Category::getCreateTime);
        
        List<Category> categories = this.list(wrapper);
        return categories.stream().map(category -> {
            CategorySimpleVO vo = new CategorySimpleVO();
            BeanUtils.copyProperties(category, vo);
            return vo;
        }).collect(java.util.stream.Collectors.toList());
    }
}
