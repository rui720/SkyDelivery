package com.sky.vo.statistics;

import lombok.Data;
import java.math.BigDecimal;

/**
 * 每日统计数据 VO
 * <p>
 * 按天统计的营业数据，包含销售额、有效订单数、取消订单数、完成率等。
 * </p>
 */
@Data
public class DailyStatisticsVO {
    private String date;
    private Integer totalSales;
    private BigDecimal totalAmount;
    private Integer validOrders;
    private Integer cancelledOrders;
    private BigDecimal completionRate;
}
