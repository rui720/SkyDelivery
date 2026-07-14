package com.sky.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sky.annotation.OperationLog;
import com.sky.service.ReviewService;
import com.sky.tool.Result;
import com.sky.vo.review.ReviewVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 管理端评价管理控制器
 * <p>
 * 提供管理端查看评价列表/详情、回复评价等功能。
 * </p>
 */
@RestController
@RequestMapping("/api/admin/review")
@RequiredArgsConstructor
@Tag(name = "评价管理", description = "查看评价列表/详情、回复评价")
public class AdminReviewController {

    private final ReviewService reviewService;

    @Operation(summary = "查询评价列表", description = "按菜品、订单、评分等条件筛选")
    @GetMapping("/list")
    public Result<Page<ReviewVO>> list(
            @RequestParam(required = false) Long dishId,
            @RequestParam(required = false) Long orderId,
            @RequestParam(required = false) Integer rating,
            @RequestParam(required = false) Boolean hasReply,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        return Result.success(reviewService.getReviewList(dishId, orderId, rating, hasReply, page, size));
    }

    @Operation(summary = "查询评价详情")
    @GetMapping("/detail/{id}")
    public Result<ReviewVO> detail(@PathVariable Long id) {
        return Result.success(reviewService.getReviewById(id));
    }

    @Operation(summary = "回复评价")
    @OperationLog("回复评价")
    @PostMapping("/reply/{id}")
    public Result<String> reply(@PathVariable Long id, @RequestBody Map<String, String> params) {
        String reply = params.get("reply");
        reviewService.replyReview(id, reply);
        return Result.success("回复成功");
    }
}