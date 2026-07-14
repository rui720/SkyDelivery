package com.sky.controller.user;

import com.sky.service.CategoryService;
import com.sky.service.DishService;
import com.sky.service.UserFavoriteService;
import com.sky.tool.Result;
import com.sky.service.OssImageService;
import com.sky.util.UserContext;
import com.sky.vo.dish.DishDetailVO;
import com.sky.vo.user.UserCategoryVO;
import com.sky.vo.user.UserDishVO;
import com.sky.vo.category.CategorySimpleVO;
import com.sky.vo.dish.DishSimpleVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 用户端菜品展示控制器
 * <p>
 * 提供 C 端用户查看分类列表、菜品列表、菜品详情等功能。
 * 支持 Redis 缓存菜品数据。
 * </p>
 */
@RestController
@RequestMapping("/api/user/dish")
@RequiredArgsConstructor
@Tag(name = "C端-菜品展示", description = "分类列表、菜品列表、菜品详情浏览")
public class UserDishController {

    private final DishService dishService;
    private final CategoryService categoryService;
    private final RedisTemplate<String, Object> redisTemplate;
    private final OssImageService ossImageService;
    private final UserFavoriteService userFavoriteService;
    private final UserContext userContext;

    @Operation(summary = "查询分类列表")
    @GetMapping("/category/list")
    public Result<List<UserCategoryVO>> categoryList() {
        String key = "dish:category:list";
        @SuppressWarnings("unchecked")
        List<UserCategoryVO> cached = (List<UserCategoryVO>) redisTemplate.opsForValue().get(key);
        if (cached != null) {
            return Result.success(cached);
        }

        List<CategorySimpleVO> list = categoryService.getCategoryList(1, 1);
        List<UserCategoryVO> result = list.stream().map(cat -> {
            UserCategoryVO vo = new UserCategoryVO();
            BeanUtils.copyProperties(cat, vo);
            return vo;
        }).collect(Collectors.toList());

        redisTemplate.opsForValue().set(key, result, 1, TimeUnit.HOURS);
        return Result.success(result);
    }

    @Operation(summary = "查询菜品列表", description = "按分类或名称筛选，返回收藏状态")
    @GetMapping("/list")
    public Result<List<UserDishVO>> dishList(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String name) {
        String key = "dish:list:" + (categoryId != null ? categoryId : "all") + ":" + (name != null ? name : "");
        @SuppressWarnings("unchecked")
        List<UserDishVO> cached = (List<UserDishVO>) redisTemplate.opsForValue().get(key);
        if (cached != null) {
            return Result.success(cached);
        }

        List<DishSimpleVO> list = dishService.searchDish(name, 1, categoryId);

        List<UserDishVO> result = list.stream().map(dish -> {
            UserDishVO vo = new UserDishVO();
            BeanUtils.copyProperties(dish, vo);
            vo.setImage(ossImageService.convertUrl(dish.getImage()));
            return vo;
        }).collect(Collectors.toList());

        redisTemplate.opsForValue().set(key, result, 30, TimeUnit.MINUTES);
        return Result.success(result);
    }

    @Operation(summary = "查询收藏菜品列表", description = "获取当前用户收藏的所有菜品")
    @GetMapping("/favorite/list")
    public Result<List<UserDishVO>> favoriteList() {
        Long userId = userContext.getCurrentUserId();
        Set<Long> favoriteDishIds = userFavoriteService.getUserFavoriteDishIds(userId);

        if (favoriteDishIds.isEmpty()) {
            return Result.success(List.of());
        }

        List<DishSimpleVO> list = dishService.searchDish(null, 1, null);
        List<UserDishVO> result = list.stream()
                .filter(dish -> favoriteDishIds.contains(dish.getId()))
                .map(dish -> {
                    UserDishVO vo = new UserDishVO();
                    BeanUtils.copyProperties(dish, vo);
                    vo.setImage(ossImageService.convertUrl(dish.getImage()));
                    vo.setIsFavorite(true);
                    return vo;
                }).collect(Collectors.toList());

        return Result.success(result);
    }

    @Operation(summary = "查询菜品详情")
    @GetMapping("/detail/{id}")
    public Result<UserDishVO> dishDetail(@PathVariable Long id) {
        String key = "dish:detail:" + id;
        @SuppressWarnings("unchecked")
        UserDishVO cached = (UserDishVO) redisTemplate.opsForValue().get(key);
        if (cached != null) {
            return Result.success(cached);
        }

        DishDetailVO detail = dishService.getDetailById(id);
        UserDishVO vo = new UserDishVO();
        BeanUtils.copyProperties(detail, vo);
        vo.setImage(ossImageService.convertUrl(vo.getImage()));

        redisTemplate.opsForValue().set(key, vo, 30, TimeUnit.MINUTES);
        return Result.success(vo);
    }
}