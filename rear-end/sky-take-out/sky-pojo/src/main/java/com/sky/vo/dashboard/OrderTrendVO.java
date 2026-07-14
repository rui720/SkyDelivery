package com.sky.vo.dashboard;

import lombok.Data;

/**
 * 订单趋势数据 VO
 * <p>
 * 按天统计的订单趋势数据，包含日期、订单数和金额。
 * </p>
 */
@Data
public class OrderTrendVO {
    private String date;
    private Integer orderCount;
    private Double amount;
}
