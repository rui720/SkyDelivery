package com.sky.vo.rider;

import lombok.Data;

/**
 * 骑手统计数据 VO
 * <p>
 * 骑手今日接单概览，包含今日订单数、配送中订单数和已完成订单数。
 * </p>
 */
@Data
public class RiderStatVO {
    private Integer todayOrders;
    private Integer deliveringOrders;
    private Integer completedOrders;
}
