package com.sky.controller.user;

import com.sky.util.UserContext;
import com.sky.entity.UserFavorite;
import com.sky.service.UserFavoriteService;
import com.sky.tool.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 用户端收藏控制器
 * <p>
 * 提供 C 端用户收藏/取消收藏菜品或套餐，及查看收藏列表功能。
 * </p>
 */
@RestController
@RequestMapping("/api/user/favorite")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "C端-收藏管理", description = "收藏/取消收藏菜品或套餐")
public class UserFavoriteController {

    private final UserFavoriteService userFavoriteService;
    private final UserContext userContext;

    @Operation(summary = "查询收藏列表")
    @GetMapping("/list")
    public Result<List<UserFavorite>> list() {
        Long userId = userContext.getCurrentUserId();
        return Result.success(userFavoriteService.getUserFavorites(userId));
    }

    @Operation(summary = "添加收藏")
    @PostMapping("/add")
    public Result<String> add(@RequestBody Map<String, Object> params) {
        try {
            Long userId = userContext.getCurrentUserId();
            Long dishId = params.get("dishId") != null ? Long.valueOf(params.get("dishId").toString()) : null;
            Long setmealId = params.get("setmealId") != null ? Long.valueOf(params.get("setmealId").toString()) : null;
            userFavoriteService.addFavorite(userId, dishId, setmealId);
            return Result.success("收藏成功");
        } catch (RuntimeException e) {
            log.error("收藏失败: ", e);
            throw e;
        }
    }

    @Operation(summary = "取消收藏")
    @DeleteMapping("/remove")
    public Result<String> remove(@RequestBody Map<String, Object> params) {
        try {
            Long userId = userContext.getCurrentUserId();
            Long dishId = params.get("dishId") != null ? Long.valueOf(params.get("dishId").toString()) : null;
            Long setmealId = params.get("setmealId") != null ? Long.valueOf(params.get("setmealId").toString()) : null;
            userFavoriteService.removeFavorite(userId, dishId, setmealId);
            return Result.success("取消收藏成功");
        } catch (RuntimeException e) {
            log.error("取消收藏失败: ", e);
            throw e;
        }
    }

    @Operation(summary = "检查是否已收藏")
    @GetMapping("/check")
    public Result<Boolean> check(
            @RequestParam(required = false) Long dishId,
            @RequestParam(required = false) Long setmealId) {
        Long userId = userContext.getCurrentUserId();
        return Result.success(userFavoriteService.isFavorite(userId, dishId, setmealId));
    }

    @Operation(summary = "批量检查收藏状态")
    @GetMapping("/batch-check")
    public Result<Map<String, Boolean>> batchCheck(@RequestParam String ids) {
        Long userId = userContext.getCurrentUserId();
        Map<String, Boolean> result = userFavoriteService.batchCheckFavorite(userId, ids);
        return Result.success(result);
    }
}