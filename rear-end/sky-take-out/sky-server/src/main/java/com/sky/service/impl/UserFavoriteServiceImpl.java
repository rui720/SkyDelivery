package com.sky.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sky.entity.UserFavorite;
import com.sky.mapper.UserFavoriteMapper;
import com.sky.service.UserFavoriteService;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 用户收藏服务实现
 * <p>
 * 实现用户收藏/取消收藏菜品或套餐，及查看收藏列表功能。
 * </p>
 */
@Service
public class UserFavoriteServiceImpl extends ServiceImpl<UserFavoriteMapper, UserFavorite> implements UserFavoriteService {

    @Override
    public List<UserFavorite> getUserFavorites(Long userId) {
        return this.list(new LambdaQueryWrapper<UserFavorite>()
                .eq(UserFavorite::getUserId, userId)
                .orderByDesc(UserFavorite::getCreateTime));
    }

    @Override
    public void addFavorite(Long userId, Long dishId, Long setmealId) {
        LambdaQueryWrapper<UserFavorite> wrapper = new LambdaQueryWrapper<UserFavorite>()
                .eq(UserFavorite::getUserId, userId);
        if (dishId != null) wrapper.eq(UserFavorite::getDishId, dishId);
        if (setmealId != null) wrapper.eq(UserFavorite::getSetmealId, setmealId);

        if (this.count(wrapper) > 0) return;

        UserFavorite favorite = new UserFavorite();
        favorite.setUserId(userId);
        favorite.setDishId(dishId);
        favorite.setSetmealId(setmealId);
        this.save(favorite);
    }

    @Override
    public void removeFavorite(Long userId, Long dishId, Long setmealId) {
        LambdaQueryWrapper<UserFavorite> wrapper = new LambdaQueryWrapper<UserFavorite>()
                .eq(UserFavorite::getUserId, userId);
        if (dishId != null) wrapper.eq(UserFavorite::getDishId, dishId);
        if (setmealId != null) wrapper.eq(UserFavorite::getSetmealId, setmealId);
        this.remove(wrapper);
    }

    @Override
    public boolean isFavorite(Long userId, Long dishId, Long setmealId) {
        LambdaQueryWrapper<UserFavorite> wrapper = new LambdaQueryWrapper<UserFavorite>()
                .eq(UserFavorite::getUserId, userId);
        if (dishId != null) wrapper.eq(UserFavorite::getDishId, dishId);
        if (setmealId != null) wrapper.eq(UserFavorite::getSetmealId, setmealId);
        return this.count(wrapper) > 0;
    }

    @Override
    public Map<String, Boolean> batchCheckFavorite(Long userId, String ids) {
        Map<String, Boolean> result = new HashMap<>();
        if (ids == null || ids.isEmpty()) return result;

        List<UserFavorite> allFavorites = this.list(new LambdaQueryWrapper<UserFavorite>()
                .eq(UserFavorite::getUserId, userId));

        for (String id : ids.split(",")) {
            String[] parts = id.split("_");
            if (parts.length < 2) continue;
            String type = parts[0];
            Long itemId = Long.valueOf(parts[1]);

            boolean found = false;
            for (UserFavorite fav : allFavorites) {
                if ("dish".equals(type) && itemId.equals(fav.getDishId())) {
                    found = true;
                    break;
                }
                if ("setmeal".equals(type) && itemId.equals(fav.getSetmealId())) {
                    found = true;
                    break;
                }
            }
            result.put(id, found);
        }
        return result;
    }

    @Override
    public Set<Long> getUserFavoriteDishIds(Long userId) {
        return this.list(new LambdaQueryWrapper<UserFavorite>()
                .eq(UserFavorite::getUserId, userId)
                .isNotNull(UserFavorite::getDishId))
                .stream()
                .map(UserFavorite::getDishId)
                .collect(Collectors.toSet());
    }

    @Override
    public Set<Long> getUserFavoriteSetmealIds(Long userId) {
        return this.list(new LambdaQueryWrapper<UserFavorite>()
                .eq(UserFavorite::getUserId, userId)
                .isNotNull(UserFavorite::getSetmealId))
                .stream()
                .map(UserFavorite::getSetmealId)
                .collect(Collectors.toSet());
    }
}
