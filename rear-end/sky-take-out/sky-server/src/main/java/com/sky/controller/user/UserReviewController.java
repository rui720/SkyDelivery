package com.sky.controller.user;

import com.sky.util.UserContext;
import com.sky.entity.Review;
import com.sky.service.ReviewService;
import com.sky.tool.Result;
import com.sky.vo.review.ReviewVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 用户端评价控制器
 * <p>
 * 提供 C 端用户查看评价、提交评价功能。
 * </p>
 */
@RestController
@RequestMapping("/api/user/review")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "C端-评价管理", description = "查看评价、提交评价、修改评价")
public class UserReviewController {

    private final ReviewService reviewService;
    private final UserContext userContext;

    @Operation(summary = "查询评价列表", description = "按菜品或订单筛选")
    @GetMapping("/list")
    public Result<List<ReviewVO>> list(
            @RequestParam(required = false) Long dishId,
            @RequestParam(required = false) Long orderId) {
        Long userId = userContext.getCurrentUserId();
        return Result.success(reviewService.getReviewListByUser(userId, dishId, orderId));
    }

    @Operation(summary = "查询评价详情")
    @GetMapping("/detail/{id}")
    public Result<Review> detail(@PathVariable Long id) {
        Long userId = userContext.getCurrentUserId();
        Review review = reviewService.getById(id);
        if (review == null) {
            return Result.error("评价不存在");
        }
        if (!review.getUserId().equals(userId)) {
            return Result.error("无权查看他人评价");
        }
        // 返回原始数据（图片路径未签名转换），供编辑使用
        return Result.success(review);
    }

    @Operation(summary = "提交评价")
    @PostMapping("/submit")
    public Result<String> submit(@RequestBody Map<String, Object> params) {
        try {
            Long userId = userContext.getCurrentUserId();
            Long orderId = params.get("orderId") != null ? Long.valueOf(params.get("orderId").toString()) : null;
            Long dishId = params.get("dishId") != null ? Long.valueOf(params.get("dishId").toString()) : null;
            Integer rating = params.get("rating") != null ? Integer.valueOf(params.get("rating").toString()) : 5;
            String content = (String) params.getOrDefault("content", "");
            String images = (String) params.getOrDefault("images", "");

            reviewService.submitReview(userId, orderId, dishId, rating, content, images);
            return Result.success("评价成功");
        } catch (RuntimeException e) {
            log.error("提交评价失败: ", e);
            throw e;
        }
    }

    @Operation(summary = "修改评价")
    @PutMapping("/update")
    public Result<String> update(@RequestBody Map<String, Object> params) {
        try {
            Long userId = userContext.getCurrentUserId();
            Long reviewId = params.get("reviewId") != null ? Long.valueOf(params.get("reviewId").toString()) : null;
            Integer rating = params.get("rating") != null ? Integer.valueOf(params.get("rating").toString()) : 5;
            String content = (String) params.getOrDefault("content", "");
            String images = (String) params.getOrDefault("images", "");

            if (reviewId == null) {
                return Result.error("评价ID不能为空");
            }

            reviewService.updateReview(reviewId, userId, rating, content, images);
            return Result.success("修改成功");
        } catch (RuntimeException e) {
            log.error("修改评价失败: ", e);
            throw e;
        }
    }
}