package com.sky.controller.admin;

import com.sky.service.DashboardService;
import com.sky.tool.Result;
import com.sky.vo.dashboard.DashboardStatsVO;
import com.sky.vo.dashboard.DishRankingVO;
import com.sky.vo.dashboard.OrderStatusVO;
import com.sky.vo.dashboard.OrderTrendVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 管理端仪表盘控制器
 * <p>
 * 提供管理端首页核心数据展示：经营指标、订单趋势、菜品销量排名、
 * 告警数据、效率数据等。
 * </p>
 */
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@Tag(name = "仪表盘", description = "管理端首页经营指标、订单趋势、菜品排名等核心数据")
public class DashboardController {

    private final DashboardService dashboardService;

    @Operation(summary = "获取经营统计数据", description = "包含订单数、营业额、好评率等核心指标")
    @GetMapping("/stats")
    public Result<DashboardStatsVO> getStats() {
        DashboardStatsVO stats = dashboardService.getStats();
        return Result.success(stats);
    }

    @Operation(summary = "获取订单趋势", description = "查询近N天订单数量趋势")
    @GetMapping("/orderTrend")
    public Result<List<OrderTrendVO>> getOrderTrend(@RequestParam(defaultValue = "7") Integer days) {
        List<OrderTrendVO> trend = dashboardService.getOrderTrend(days);
        return Result.success(trend);
    }

    @Operation(summary = "获取订单状态分布")
    @GetMapping("/orderStatus")
    public Result<List<OrderStatusVO>> getOrderStatus() {
        List<OrderStatusVO> status = dashboardService.getOrderStatus();
        return Result.success(status);
    }

    @Operation(summary = "获取菜品销量排名")
    @GetMapping("/dishRanking")
    public Result<List<DishRankingVO>> getDishRanking() {
        List<DishRankingVO> ranking = dashboardService.getDishRanking();
        return Result.success(ranking);
    }

    @Operation(summary = "获取告警数据")
    @GetMapping("/alertData")
    public Result<Map<String, Object>> getAlertData() {
        return Result.success(dashboardService.getAlertData());
    }

    @Operation(summary = "获取效率数据")
    @GetMapping("/efficiency")
    public Result<Map<String, Object>> getEfficiencyData() {
        return Result.success(dashboardService.getEfficiencyData());
    }

    @Operation(summary = "获取差评菜品排名")
    @GetMapping("/badDishRanking")
    public Result<List<Map<String, Object>>> getBadDishRanking(@RequestParam(defaultValue = "10") Integer top) {
        return Result.success(dashboardService.getBadDishRanking(top));
    }
}