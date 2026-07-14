package com.sky.controller.user;

import com.sky.entity.Setmeal;
import com.sky.service.OssImageService;
import com.sky.service.SetmealService;
import com.sky.service.UserFavoriteService;
import com.sky.tool.Result;
import com.sky.util.UserContext;
import com.sky.vo.setmeal.SetmealDetailVO;
import com.sky.vo.user.SetmealVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 用户端套餐展示控制器
 * <p>
 * 提供 C 端用户查看套餐列表、套餐详情等功能。
 * </p>
 */
@RestController
@RequestMapping("/api/user/setmeal")
@RequiredArgsConstructor
@Tag(name = "C端-套餐展示", description = "套餐列表、套餐详情浏览")
public class UserSetmealController {

    private final SetmealService setmealService;
    private final OssImageService ossImageService;
    private final UserFavoriteService userFavoriteService;
    private final UserContext userContext;

    @Operation(summary = "查询套餐列表", description = "按分类筛选已上架套餐，返回收藏状态")
    @GetMapping("/list")
    public Result<List<SetmealVO>> list(
            @RequestParam(required = false) Long categoryId) {
        List<Setmeal> list = setmealService.lambdaQuery()
                .eq(Setmeal::getStatus, 1)
                .eq(categoryId != null, Setmeal::getCategoryId, categoryId)
                .orderByDesc(Setmeal::getCreateTime)
                .list();
        List<SetmealVO> result = list.stream().map(s -> {
            SetmealVO vo = new SetmealVO();
            BeanUtils.copyProperties(s, vo);
            vo.setImage(ossImageService.convertUrl(s.getImage()));
            return vo;
        }).collect(Collectors.toList());
        return Result.success(result);
    }

    @Operation(summary = "查询收藏套餐列表", description = "获取当前用户收藏的所有套餐")
    @GetMapping("/favorite/list")
    public Result<List<SetmealVO>> favoriteList() {
        Long userId = userContext.getCurrentUserId();
        Set<Long> favoriteSetmealIds = userFavoriteService.getUserFavoriteSetmealIds(userId);

        if (favoriteSetmealIds.isEmpty()) {
            return Result.success(List.of());
        }

        List<Setmeal> list = setmealService.lambdaQuery()
                .eq(Setmeal::getStatus, 1)
                .in(Setmeal::getId, favoriteSetmealIds)
                .orderByDesc(Setmeal::getCreateTime)
                .list();
        List<SetmealVO> result = list.stream().map(s -> {
            SetmealVO vo = new SetmealVO();
            BeanUtils.copyProperties(s, vo);
            vo.setImage(ossImageService.convertUrl(s.getImage()));
            vo.setIsFavorite(true);
            return vo;
        }).collect(Collectors.toList());
        return Result.success(result);
    }

    @Operation(summary = "查询套餐详情")
    @GetMapping("/detail/{id}")
    public Result<SetmealDetailVO> detail(@PathVariable Long id) {
        return Result.success(setmealService.getDetailById(id));
    }
}