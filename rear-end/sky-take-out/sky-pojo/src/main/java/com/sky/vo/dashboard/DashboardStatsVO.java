package com.sky.vo.dashboard;

import lombok.Data;
import java.math.BigDecimal;

/**
 * 仪表盘统计数据 VO
 * <p>
 * 管理端首页仪表盘展示的核心经营数据，包含营业额、订单数、
 * 客单价、实收金额、好评率、退款率等关键指标及趋势。
 * </p>
 */
@Data
public class DashboardStatsVO {
    private BigDecimal todayRevenue;      // 今日营业额
    private BigDecimal revenueTrend;      // 营业额趋势(百分比)
    private Integer todayOrders;          // 今日订单数
    private BigDecimal ordersTrend;       // 订单趋势(百分比)

    private BigDecimal avgOrderValue;     // 客单价
    private BigDecimal avgOrderTrend;     // 客单价趋势
    private BigDecimal netIncome;         // 实收金额
    private BigDecimal discountRatio;     // 优惠占比
    private BigDecimal incomeTrend;       // 实收趋势
    private BigDecimal goodReviewRate;    // 好评率
    private BigDecimal reviewTrend;       // 好评率趋势
    private BigDecimal refundRate;        // 退款率
    private BigDecimal refundTrend;       // 退款率趋势
}
