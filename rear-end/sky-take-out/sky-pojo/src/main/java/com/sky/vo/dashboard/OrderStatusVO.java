package com.sky.vo.dashboard;

import lombok.Data;

/**
 * 仪表盘订单状态统计 VO
 * <p>
 * 各状态订单的计数，用于管理端首页订单状态分布展示。
 * </p>
 */
@Data
public class OrderStatusVO {
    private Integer status;
    private String statusName;
    private Integer count;
}
