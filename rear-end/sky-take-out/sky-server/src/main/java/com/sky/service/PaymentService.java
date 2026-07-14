package com.sky.service;

import com.sky.entity.Order;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 支付服务接口
 * <p>
 * 提供支付创建、回调处理、退款、支付状态查询等功能。
 * </p>
 */
public interface PaymentService {
    String createPayment(Order order) throws Exception;

    boolean verifyCallback(Map<String, String> params) throws Exception;

    String processCallback(Map<String, String> params) throws Exception;

    boolean refundOrder(Long orderId, BigDecimal amount) throws Exception;

    String getPaymentFormByOrderId(Long orderId);

    Integer getPaymentStatus(Long orderId);

    boolean checkPaymentStatus(String orderNo);
}