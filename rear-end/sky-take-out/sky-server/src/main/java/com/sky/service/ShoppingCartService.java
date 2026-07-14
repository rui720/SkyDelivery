package com.sky.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sky.entity.ShoppingCart;
import com.sky.vo.user.UserCartVO;

import java.util.List;

/**
 * 购物车服务接口
 * <p>
 * 提供 C 端用户购物车管理：添加商品、修改数量、移除商品、清空购物车、查看列表。
 * </p>
 */
public interface ShoppingCartService extends IService<ShoppingCart> {

    List<UserCartVO> getListByUserId(Long userId);

    void addToCart(Long userId, Long dishId, Long setmealId, String dishFlavor, Integer number);

    void updateNumber(Long id, Long userId, Integer number);

    void removeItem(Long id, Long userId);

    void clearCart(Long userId);
}
