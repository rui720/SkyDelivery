package com.sky.vo.order;
import lombok.Data;

/**
 * 订单状态统计 VO
 * <p>
 * 各状态订单数量的统计结果，用于管理端首页展示。
 * </p>
 */
@Data
public class OrderStatusVO {
    private long total;      // 总数
    private long pending;    // 待接单
    private long cooking;    // 备餐中
    private long pickup;     // 待取餐
    private long delivering; // 派送中
    private long completed;  // 已完成
    private long cancelled;  // 已取消
}