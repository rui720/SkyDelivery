package com.sky.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sky.entity.Dish;
import com.sky.entity.DishFlavor;
import com.sky.entity.Setmeal;
import com.sky.entity.SetmealDish;
import com.sky.mapper.DishMapper;
import com.sky.mapper.SetmealDishMapper;
import com.sky.mapper.SetmealMapper;
import com.sky.service.DishService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sky.vo.dish.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import com.sky.exception.BusinessException;
import com.sky.service.OssImageService;
import com.sky.util.OssUtil;

/**
 * 菜品服务实现
 * <p>
 * 实现菜品增删改查、分页查询、上下架管理、菜品搜索及口味管理。
 * 涉及 {@link DishMapper}、{@link DishFlavorMapper}、{@link CategoryMapper} 等多表操作。
 * </p>
 */
@Service
@Slf4j
public class DishServiceImpl extends ServiceImpl<DishMapper, Dish> implements DishService {

    @Autowired
    private DishMapper dishMapper;

    @Autowired
    private OssImageService ossImageService;

    @Autowired
    private SetmealDishMapper setmealDishMapper;

    @Autowired
    private SetmealMapper setmealMapper;

    @Autowired
    private OssUtil ossUtil;

    private Long getOrCreateFlavorId(String flavorName) {
        DishFlavor existingFlavor = dishMapper.selectFlavorByName(flavorName);
        
        if (existingFlavor != null) {
            return existingFlavor.getId();
        }
        
        DishFlavor newFlavor = new DishFlavor();
        newFlavor.setName(flavorName);
        newFlavor.setValue(flavorName);
        dishMapper.insertFlavorRecord(newFlavor);
        
        return newFlavor.getId();
    }

    @Override
    public Page<DishPageVO> queryPage(DishQueryDTO queryDTO) {
        Page<DishPageVO> page = new Page<>(queryDTO.getPage(), queryDTO.getSize());
        Page<DishPageVO> result = dishMapper.queryPage(page, queryDTO.getName(), queryDTO.getCategoryId(), queryDTO.getStatus());

        result.getRecords().forEach(dish -> {
            List<String> flavors = dishMapper.selectFlavorsByDishId(dish.getId());
            dish.setFlavors(flavors);
            dish.setImage(ossImageService.convertUrl(dish.getImage()));
        });

        return result;
    }

    @Override
    @Cacheable(value = "dishDetail", key = "#id")
    public DishDetailVO getDetailById(Long id) {
        DishPageVO dishPageVO = dishMapper.selectDetailById(id);
        if (dishPageVO == null) {
            throw new BusinessException("菜品不存在");
        }

        DishDetailVO detailVO = new DishDetailVO();
        BeanUtils.copyProperties(dishPageVO, detailVO);
        detailVO.setImage(ossImageService.convertUrl(detailVO.getImage()));

        List<String> flavors = dishMapper.selectFlavorsByDishId(id);
        detailVO.setFlavors(flavors);

        return detailVO;
    }

    @Override
    @Transactional
    @CacheEvict(value = {"dishDetail", "dishList"}, allEntries = true)
    public void saveDish(DishSaveDTO saveDTO) {
        LambdaQueryWrapper<Dish> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Dish::getName, saveDTO.getName());
        if (this.count(wrapper) > 0) {
            throw new BusinessException("菜品名称已存在");
        }

        Dish dish = new Dish();
        BeanUtils.copyProperties(saveDTO, dish);

        // 归一化图片路径：如果是完整 URL（前端回传的签名 URL），转回相对路径
        if (dish.getImage() != null && dish.getImage().startsWith("http")) {
            String relativePath = ossUtil.getKeyFromUrl(dish.getImage());
            if (relativePath != null) {
                dish.setImage(relativePath);
            }
        }

        dish.setCreateTime(LocalDateTime.now());
        dish.setUpdateTime(LocalDateTime.now());

        this.save(dish);

        if (saveDTO.getFlavors() != null && !saveDTO.getFlavors().isEmpty()) {
            for (String flavorName : saveDTO.getFlavors()) {
                Long flavorId = getOrCreateFlavorId(flavorName);
                dishMapper.insertFlavorRelation(dish.getId(), flavorId);
            }
        }
    }

    @Override
    @Transactional
    @CacheEvict(value = {"dishDetail", "dishList"}, allEntries = true)
    public void updateDish(DishSaveDTO saveDTO) {
        if (saveDTO.getId() == null) {
            throw new BusinessException("菜品ID不能为空");
        }

        // 获取旧菜品信息（用于对比图片是否变更）
        Dish oldDish = this.getById(saveDTO.getId());
        if (oldDish == null) {
            throw new BusinessException("菜品不存在");
        }

        int count = dishMapper.countByNameExcludeId(saveDTO.getName(), saveDTO.getId());
        if (count > 0) {
            throw new BusinessException("菜品名称已存在");
        }

        Dish dish = new Dish();
        BeanUtils.copyProperties(saveDTO, dish);

        // 归一化图片路径：如果是完整 URL（前端回传的签名 URL），转回相对路径
        if (dish.getImage() != null && dish.getImage().startsWith("http")) {
            String relativePath = ossUtil.getKeyFromUrl(dish.getImage());
            if (relativePath != null) {
                dish.setImage(relativePath);
            }
        }

        dish.setUpdateTime(LocalDateTime.now());

        this.updateById(dish);

        // 图片被替换时，删除 OSS 上的旧图片
        // 将新旧图片都归一化为相对路径进行比较
        String newImage = dish.getImage();
        String oldImage = oldDish.getImage();
        String oldImageKey = (oldImage != null && oldImage.startsWith("http"))
                ? ossUtil.getKeyFromUrl(oldImage)
                : oldImage;

        if (oldImageKey != null && !oldImageKey.isEmpty()
                && !oldImageKey.equals(newImage)) {
            try {
                ossUtil.deleteByKey(oldImageKey);
                log.info("删除旧菜品图片成功: {}", oldImageKey);
            } catch (Exception e) {
                log.warn("删除旧菜品图片失败，不影响更新: {}", oldImageKey, e);
            }
        }

        dishMapper.deleteFlavorsByDishId(saveDTO.getId());
        if (saveDTO.getFlavors() != null && !saveDTO.getFlavors().isEmpty()) {
            for (String flavorName : saveDTO.getFlavors()) {
                Long flavorId = getOrCreateFlavorId(flavorName);
                dishMapper.insertFlavorRelation(saveDTO.getId(), flavorId);
            }
        }
    }

    @Override
    @Transactional
    public void deleteDish(Long id) {
        deleteDish(id, false);
    }

    @Override
    @Transactional
    @CacheEvict(value = {"dishDetail", "dishList"}, allEntries = true)
    public void deleteDish(Long id, boolean force) {
        // 先查出菜品信息（用于获取图片路径及引用检查）
        Dish dish = this.getById(id);
        if (dish == null) {
            throw new BusinessException("菜品不存在");
        }

        // 检查菜品是否被套餐引用
        LambdaQueryWrapper<SetmealDish> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SetmealDish::getDishId, id);
        List<SetmealDish> references = setmealDishMapper.selectList(wrapper);

        if (!references.isEmpty()) {
            List<Long> setmealIds = references.stream()
                    .map(SetmealDish::getSetmealId)
                    .collect(Collectors.toList());
            List<Setmeal> setmeals = setmealMapper.selectBatchIds(setmealIds);
            String names = setmeals.stream()
                    .map(Setmeal::getName)
                    .collect(Collectors.joining("、"));

            if (!force) {
                throw new BusinessException(409, "该菜品已被套餐「" + names + "」引用，删除后套餐中的该菜品也将被移除，是否确认删除？");
            }

            // force 模式：同时删除套餐中的关联记录
            for (SetmealDish ref : references) {
                setmealDishMapper.deleteById(ref.getId());
            }
        }

        // 删除菜品对应的 OSS 图片（先归一化为相对路径）
        String image = dish.getImage();
        String imageKey = (image != null && image.startsWith("http"))
                ? ossUtil.getKeyFromUrl(image)
                : image;
        if (imageKey != null && !imageKey.isEmpty()) {
            try {
                ossUtil.deleteByKey(imageKey);
                log.info("删除菜品图片成功: {}", imageKey);
            } catch (Exception e) {
                log.warn("删除菜品图片失败，不影响菜品删除: {}", imageKey, e);
            }
        }

        this.removeById(id);
        dishMapper.deleteFlavorsByDishId(id);
    }

    @Override
    @Transactional
    @CacheEvict(value = {"dishDetail", "dishList"}, allEntries = true)
    public void toggleStatus(Long id, Integer status) {
        Dish dish = this.getById(id);
        if (dish == null) {
            throw new BusinessException("菜品不存在");
        }

        dish.setStatus(status);
        dish.setUpdateTime(LocalDateTime.now());
        this.updateById(dish);
    }

    @Override
    @Cacheable(value = "dishList", key = "#name + ':' + #status + ':' + #categoryId")
    public List<DishSimpleVO> searchDish(String name, Integer status, Long categoryId) {
        List<DishSimpleVO> list = dishMapper.searchDish(name, status, categoryId);
        list.forEach(dish -> {
            List<String> flavors = dishMapper.selectFlavorsByDishId(dish.getId());
            dish.setFlavors(flavors);
            dish.setImage(ossImageService.convertUrl(dish.getImage()));
        });
        return list;
    }
}
