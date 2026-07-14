package com.sky.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sky.entity.Category;
import com.sky.entity.OrderDetail;
import com.sky.entity.Setmeal;
import com.sky.entity.SetmealDish;
import com.sky.mapper.CategoryMapper;
import com.sky.mapper.OrderDetailMapper;
import com.sky.mapper.SetmealDishMapper;
import com.sky.mapper.SetmealMapper;
import com.sky.service.SetmealService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sky.vo.setmeal.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import com.sky.exception.BusinessException;
import com.sky.service.OssImageService;
import com.sky.util.OssUtil;

/**
 * 套餐服务实现
 * <p>
 * 实现套餐增删改查、分页查询、上下架管理。
 * 涉及 {@link SetmealMapper}、{@link SetmealDishMapper}、{@link CategoryMapper} 等多表操作。
 * </p>
 */
@Slf4j
@Service
public class SetmealServiceImpl extends ServiceImpl<SetmealMapper, Setmeal> implements SetmealService {

    @Autowired
    private SetmealMapper setmealMapper;

    @Autowired
    private CategoryMapper categoryMapper;

    @Autowired
    private SetmealDishMapper setmealDishMapper;

    @Autowired
    private OssImageService ossImageService;

    @Autowired
    private OrderDetailMapper orderDetailMapper;

    @Autowired
    private OssUtil ossUtil;

    @Override
    public Page<SetmealPageVO> queryPage(SetmealQueryDTO queryDTO) {
        LambdaQueryWrapper<Setmeal> wrapper = new LambdaQueryWrapper<>();

        if (StrUtil.isNotBlank(queryDTO.getName())) {
            wrapper.like(Setmeal::getName, queryDTO.getName());
        }

        if (queryDTO.getCategoryId() != null) {
            wrapper.eq(Setmeal::getCategoryId, queryDTO.getCategoryId());
        }

        if (queryDTO.getStatus() != null) {
            wrapper.eq(Setmeal::getStatus, queryDTO.getStatus());
        }

        wrapper.orderByDesc(Setmeal::getCreateTime);

        Page<Setmeal> page = new Page<>(queryDTO.getPage(), queryDTO.getSize());
        page = this.page(page, wrapper);

        Page<SetmealPageVO> dtoPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        dtoPage.setRecords(page.getRecords().stream().map(setmeal -> {
            SetmealPageVO dto = new SetmealPageVO();
            BeanUtils.copyProperties(setmeal, dto);
            dto.setImage(ossImageService.convertUrl(setmeal.getImage()));

            Category category = categoryMapper.selectById(setmeal.getCategoryId());
            if (category != null) {
                dto.setCategoryName(category.getName());
            }

            return dto;
        }).toList());

        return dtoPage;
    }

    @Override
    @Cacheable(value = "setmealDetail", key = "#id")
    public SetmealDetailVO getDetailById(Long id) {
        Setmeal setmeal = this.getById(id);
        if (setmeal == null) {
            throw new BusinessException("套餐不存在");
        }

        SetmealDetailVO dto = new SetmealDetailVO();
        BeanUtils.copyProperties(setmeal, dto);
        dto.setImage(ossImageService.convertUrl(setmeal.getImage()));

        Category category = categoryMapper.selectById(setmeal.getCategoryId());
        if (category != null) {
            dto.setCategoryName(category.getName());
        }

        LambdaQueryWrapper<SetmealDish> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SetmealDish::getSetmealId, id);
        List<SetmealDish> setmealDishes = setmealDishMapper.selectList(wrapper);

        dto.setSetmealDishes(setmealDishes.stream().map(dish -> {
            SetmealDishDTO dishDTO = new SetmealDishDTO();
            BeanUtils.copyProperties(dish, dishDTO);
            return dishDTO;
        }).toList());

        return dto;
    }

    @Override
    @Transactional
    @CacheEvict(value = {"setmealDetail", "setmealList"}, allEntries = true)
    public void saveSetmeal(SetmealSaveDTO saveDTO) {
        int count = setmealMapper.countByNameExcludeId(saveDTO.getName(), 0L);
        if (count > 0) {
            throw new BusinessException("套餐名称已存在");
        }

        Setmeal setmeal = new Setmeal();
        BeanUtils.copyProperties(saveDTO, setmeal);

        // 归一化图片路径：如果是完整 URL（前端回传的签名 URL），转回相对路径
        if (setmeal.getImage() != null && setmeal.getImage().startsWith("http")) {
            String relativePath = ossUtil.getKeyFromUrl(setmeal.getImage());
            if (relativePath != null) {
                setmeal.setImage(relativePath);
                log.info("[Setmeal] 图片从完整URL归一化为相对路径: {}", relativePath);
            }
        }

        if (setmeal.getStatus() == null) {
            setmeal.setStatus(1);
        }

        this.save(setmeal);
        log.info("[Setmeal] 套餐已保存, ID={}, image={}", setmeal.getId(), setmeal.getImage());

        for (SetmealDishDTO dishDTO : saveDTO.getSetmealDishes()) {
            SetmealDish setmealDish = new SetmealDish();
            BeanUtils.copyProperties(dishDTO, setmealDish);
            setmealDish.setSetmealId(setmeal.getId());
            setmealDishMapper.insert(setmealDish);
        }
    }

    @Override
    @Transactional
    @CacheEvict(value = {"setmealDetail", "setmealList"}, allEntries = true)
    public void updateSetmeal(SetmealSaveDTO saveDTO) {
        if (saveDTO.getId() == null) {
            throw new BusinessException("套餐ID不能为空");
        }

        int count = setmealMapper.countByNameExcludeId(saveDTO.getName(), saveDTO.getId());
        if (count > 0) {
            throw new BusinessException("套餐名称已存在");
        }

        Setmeal oldSetmeal = this.getById(saveDTO.getId());
        if (oldSetmeal == null) {
            throw new BusinessException("套餐不存在");
        }

        String oldImage = oldSetmeal.getImage();
        log.info("[Setmeal] 编辑套餐 {}, saveDTO.image={}, oldImage={}", saveDTO.getId(), saveDTO.getImage(), oldImage);

        Setmeal setmeal = new Setmeal();
        BeanUtils.copyProperties(saveDTO, setmeal);

        // 归一化图片路径：如果是完整 URL（前端回传的签名 URL），转回相对路径
        if (setmeal.getImage() != null && setmeal.getImage().startsWith("http")) {
            String relativePath = ossUtil.getKeyFromUrl(setmeal.getImage());
            if (relativePath != null) {
                setmeal.setImage(relativePath);
            }
        }

        this.updateById(setmeal);

        // 图片被替换时，删除 OSS 上的旧图片
        String newImage = setmeal.getImage();
        String oldImageKey = (oldImage != null && oldImage.startsWith("http"))
                ? ossUtil.getKeyFromUrl(oldImage)
                : oldImage;

        if (oldImageKey != null && !oldImageKey.isEmpty()
                && !oldImageKey.equals(newImage)) {
            try {
                ossUtil.deleteByKey(oldImageKey);
                log.info("[Setmeal] 删除旧套餐图片成功: {}", oldImageKey);
            } catch (Exception e) {
                log.warn("[Setmeal] 删除旧套餐图片失败，不影响更新: {}", oldImageKey, e);
            }
        }

        // 删除旧关联菜品，重新插入
        LambdaQueryWrapper<SetmealDish> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SetmealDish::getSetmealId, saveDTO.getId());
        setmealDishMapper.delete(wrapper);

        if (saveDTO.getSetmealDishes() != null && !saveDTO.getSetmealDishes().isEmpty()) {
            for (SetmealDishDTO dishDTO : saveDTO.getSetmealDishes()) {
                SetmealDish setmealDish = new SetmealDish();
                BeanUtils.copyProperties(dishDTO, setmealDish);
                setmealDish.setSetmealId(setmeal.getId());
                setmealDishMapper.insert(setmealDish);
            }
        }
    }

    @Override
    @Transactional
    public void deleteSetmeal(Long id) {
        deleteSetmeal(id, false);
    }

    @Override
    @Transactional
    @CacheEvict(value = {"setmealDetail", "setmealList"}, allEntries = true)
    public void deleteSetmeal(Long id, boolean force) {
        // 查出套餐信息（用于获取图片路径）
        Setmeal setmeal = this.getById(id);
        if (setmeal == null) {
            throw new BusinessException("套餐不存在");
        }

        // 检查套餐是否被订单引用
        LambdaQueryWrapper<OrderDetail> orderWrapper = new LambdaQueryWrapper<>();
        orderWrapper.eq(OrderDetail::getSetmealId, id);
        List<OrderDetail> orderRefs = orderDetailMapper.selectList(orderWrapper);

        if (!orderRefs.isEmpty()) {
            if (!force) {
                throw new BusinessException(409, "该套餐已被订单引用，删除后将影响相关订单记录，是否确认删除？");
            }

            // force 模式：同时删除订单明细中的关联记录
            for (OrderDetail ref : orderRefs) {
                orderDetailMapper.deleteById(ref.getId());
            }
        }

        // 删除套餐对应的 OSS 图片（先归一化为相对路径）
        String image = setmeal.getImage();
        String imageKey = (image != null && image.startsWith("http"))
                ? ossUtil.getKeyFromUrl(image)
                : image;
        if (imageKey != null && !imageKey.isEmpty()) {
            try {
                ossUtil.deleteByKey(imageKey);
                log.info("删除套餐图片成功: {}", imageKey);
            } catch (Exception e) {
                log.warn("删除套餐图片失败，不影响套餐删除: {}", imageKey, e);
            }
        }

        LambdaQueryWrapper<SetmealDish> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SetmealDish::getSetmealId, id);
        setmealDishMapper.delete(wrapper);

        if (!this.removeById(id)) {
            throw new BusinessException("删除失败，套餐不存在");
        }
    }

    @Override
    @Transactional
    @CacheEvict(value = {"setmealDetail", "setmealList"}, allEntries = true)
    public void toggleStatus(Long id, Integer status) {
        Setmeal setmeal = new Setmeal();
        setmeal.setId(id);
        setmeal.setStatus(status);
        if (!this.updateById(setmeal)) {
            throw new BusinessException("状态切换失败");
        }
    }
}
