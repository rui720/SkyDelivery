package com.sky.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.github.pagehelper.PageInfo;
import com.sky.entity.Order;
import com.sky.vo.order.OrderRecordVO;
import com.sky.vo.order.OrderStatusVO;
import com.sky.vo.order.OrderVO;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 管理端订单服务接口
 * <p>
 * 提供管理端订单查询、状态流转（接单/拒单/备餐完成/配送）、
 * 状态统计及支付方式/订单状态文字转换等功能。
 * </p>
 */
public interface OrderService extends IService<Order> {
    PageInfo<OrderVO> getOrderListWithDetails(Integer page, Integer pageSize, String keyword, Integer status, LocalDate date, Boolean within24h, Integer refundStatus);

    OrderVO getOrderWithDetailsById(Long orderId);

    String convertPayMethod(Integer payMethod);

    String convertOrderStatus(Integer status);

    OrderStatusVO getOrderStatusStatistics(Boolean within24h);

    void acceptOrder(Long orderId);

    void rejectOrder(Long orderId, String reason);

    void completeCooking(Long orderId);

    void startDelivery(Long orderId);

    void completeDelivery(Long orderId);

    void approveRefund(Long orderId);

    void approveRefundWithPickup(Long orderId);

    void rejectRefund(Long orderId, String reason);

    void replyRefund(Long orderId, String reply);

    PageInfo<OrderRecordVO> getOrderRecordList(Integer page, Integer pageSize, String keyword, Integer status,
                                                LocalDate startDate, LocalDate endDate,
                                                BigDecimal minAmount, BigDecimal maxAmount, Integer dishType);
}
