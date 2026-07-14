package com.sky.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sky.entity.Dish;
import com.sky.entity.Setmeal;
import com.sky.entity.ShoppingCart;
import com.sky.mapper.DishMapper;
import com.sky.mapper.SetmealMapper;
import com.sky.mapper.ShoppingCartMapper;
import com.sky.service.ShoppingCartService;
import com.sky.vo.user.UserCartVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;
import com.sky.exception.BusinessException;
import com.sky.service.OssImageService;
import java.time.LocalDateTime;

/**
 * 购物车服务实现
 * <p>
 * 实现 C 端用户购物车管理：添加商品（含库存校验）、修改数量、移除商品、清空购物车。
 * </p>
 */
@Service
public class ShoppingCartServiceImpl extends ServiceImpl<ShoppingCartMapper, ShoppingCart> implements ShoppingCartService {

    @Autowired
    private DishMapper dishMapper;

    @Autowired
    private SetmealMapper setmealMapper;

    @Autowired
    private OssImageService ossImageService;

    @Override
    public List<UserCartVO> getListByUserId(Long userId) {
        LambdaQueryWrapper<ShoppingCart> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ShoppingCart::getUserId, userId)
                .orderByDesc(ShoppingCart::getCreateTime);
        List<ShoppingCart> list = this.list(wrapper);
        return list.stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void addToCart(Long userId, Long dishId, Long setmealId, String dishFlavor, Integer number) {
        LambdaQueryWrapper<ShoppingCart> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ShoppingCart::getUserId, userId);

        if (dishId != null) {
            wrapper.eq(ShoppingCart::getDishId, dishId);
        } else {
            wrapper.isNull(ShoppingCart::getDishId);
        }

        if (setmealId != null) {
            wrapper.eq(ShoppingCart::getSetmealId, setmealId);
        } else {
            wrapper.isNull(ShoppingCart::getSetmealId);
        }

        if (dishFlavor != null) {
            wrapper.eq(ShoppingCart::getDishFlavor, dishFlavor);
        } else {
            wrapper.isNull(ShoppingCart::getDishFlavor);
        }

        ShoppingCart exist = this.getOne(wrapper, false);

        if (exist != null) {
            exist.setNumber(exist.getNumber() + (number != null ? number : 1));
            this.updateById(exist);
        } else {
            ShoppingCart cart = new ShoppingCart();
            cart.setUserId(userId);
            cart.setDishId(dishId);
            cart.setSetmealId(setmealId);
            cart.setDishFlavor(dishFlavor);
            cart.setNumber(number != null ? number : 1);
            cart.setCreateTime(LocalDateTime.now());

            if (dishId != null) {
                Dish dish = dishMapper.selectById(dishId);
                if (dish == null) {
                    throw new BusinessException("菜品不存在");
                }
                if (dish.getStatus() != null && dish.getStatus() == 0) {
                    throw new BusinessException("该菜品已停售，无法添加到购物车");
                }
                cart.setName(dish.getName());
                cart.setImage(dish.getImage());
                cart.setAmount(dish.getPrice());
            } else if (setmealId != null) {
                Setmeal setmeal = setmealMapper.selectById(setmealId);
                if (setmeal == null) {
                    throw new BusinessException("套餐不存在");
                }
                if (setmeal.getStatus() != null && setmeal.getStatus() == 0) {
                    throw new BusinessException("该套餐已停售，无法添加到购物车");
                }
                cart.setName(setmeal.getName());
                cart.setImage(setmeal.getImage());
                cart.setAmount(setmeal.getPrice());
            }

            this.save(cart);
        }
    }

    @Override
    @Transactional
    public void updateNumber(Long id, Long userId, Integer number) {
        ShoppingCart cart = this.getById(id);
        if (cart == null || !cart.getUserId().equals(userId)) {
            throw new BusinessException("购物车记录不存在");
        }
        cart.setNumber(number);
        this.updateById(cart);
    }

    @Override
    @Transactional
    public void removeItem(Long id, Long userId) {
        ShoppingCart cart = this.getById(id);
        if (cart == null || !cart.getUserId().equals(userId)) {
            throw new BusinessException("购物车记录不存在");
        }
        this.removeById(id);
    }

    @Override
    @Transactional
    public void clearCart(Long userId) {
        LambdaQueryWrapper<ShoppingCart> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ShoppingCart::getUserId, userId);
        this.remove(wrapper);
    }

    private UserCartVO toVO(ShoppingCart cart) {
        UserCartVO vo = new UserCartVO();
        vo.setId(cart.getId());
        vo.setDishId(cart.getDishId());
        vo.setSetmealId(cart.getSetmealId());
        vo.setName(cart.getName());
        vo.setImage(ossImageService.convertUrl(cart.getImage()));
        vo.setAmount(cart.getAmount());
        vo.setDishFlavor(cart.getDishFlavor());
        vo.setNumber(cart.getNumber());
        return vo;
    }
}
