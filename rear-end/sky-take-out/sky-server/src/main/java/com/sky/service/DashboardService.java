package com.sky.service;

import com.sky.vo.dashboard.DashboardStatsVO;
import com.sky.vo.dashboard.DishRankingVO;
import com.sky.vo.dashboard.OrderStatusVO;
import com.sky.vo.dashboard.OrderTrendVO;

import java.util.List;
import java.util.Map;

/**
 * 仪表盘服务接口
 * <p>
 * 提供管理端首页数据聚合：核心经营指标、订单趋势、菜品排名、
 * 告警数据、效率数据等。
 * </p>
 */
public interface DashboardService {
    DashboardStatsVO getStats();

    List<OrderTrendVO> getOrderTrend(Integer days);

    List<OrderStatusVO> getOrderStatus();

    List<DishRankingVO> getDishRanking();

    Map<String, Object> getAlertData();

    Map<String, Object> getEfficiencyData();

    List<Map<String, Object>> getBadDishRanking(Integer top);
}
