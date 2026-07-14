package com.sky.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sky.entity.UserFavorite;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 用户收藏服务接口
 * <p>
 * 提供用户收藏/取消收藏菜品或套餐，及查看收藏列表功能。
 * </p>
 */
public interface UserFavoriteService extends IService<UserFavorite> {
    List<UserFavorite> getUserFavorites(Long userId);

    void addFavorite(Long userId, Long dishId, Long setmealId);

    void removeFavorite(Long userId, Long dishId, Long setmealId);

    boolean isFavorite(Long userId, Long dishId, Long setmealId);

    Map<String, Boolean> batchCheckFavorite(Long userId, String ids);

    Set<Long> getUserFavoriteDishIds(Long userId);

    Set<Long> getUserFavoriteSetmealIds(Long userId);
}
