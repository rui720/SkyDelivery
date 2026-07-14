package com.sky.service.impl;

import com.alipay.api.AlipayApiException;
import com.alipay.api.AlipayClient;
import com.alipay.api.CertAlipayRequest;
import com.alipay.api.DefaultAlipayClient;
import com.alipay.api.internal.util.AlipaySignature;
import com.alipay.api.request.AlipayTradePagePayRequest;
import com.alipay.api.request.AlipayTradeRefundRequest;
import com.alipay.api.response.AlipayTradePagePayResponse;
import com.alipay.api.response.AlipayTradeRefundResponse;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sky.config.AlipayConfig;
import com.sky.entity.Order;
import com.sky.mapper.OrderMapper;
import com.sky.service.PaymentService;
import com.sky.websocket.OrderWebSocketHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 支付服务实现
 * <p>
 * 基于支付宝 SDK 实现支付创建、回调验签、退款、支付状态查询等功能。
 * 使用 {@link AlipayConfig} 配置参数进行支付宝接口调用。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final AlipayConfig alipayConfig;
    private final OrderMapper orderMapper;
    private final OrderWebSocketHandler webSocketHandler;

    /**
     * 创建支付宝客户端（证书模式）
     */
    private AlipayClient getAlipayClient() throws Exception {
        CertAlipayRequest certRequest = new CertAlipayRequest();
        certRequest.setServerUrl(alipayConfig.getGatewayUrl());
        certRequest.setAppId(alipayConfig.getAppId());
        certRequest.setPrivateKey(alipayConfig.getAppPrivateKey());
        certRequest.setFormat(alipayConfig.getFormat());
        certRequest.setCharset(alipayConfig.getCharset());
        certRequest.setSignType(alipayConfig.getSignType());
        certRequest.setCertPath(alipayConfig.getAppCertPath());
        certRequest.setAlipayPublicCertPath(alipayConfig.getAlipayCertPath());
        certRequest.setRootCertPath(alipayConfig.getAlipayRootCertPath());
        return new DefaultAlipayClient(certRequest);
    }

    @Override
    public String createPayment(Order order) throws Exception {
        if (!alipayConfig.isEnabled()) {
            log.info("支付宝未启用（模拟模式）: 订单{}支付成功", order.getNumber());
            order.setPayMethod(2);
            order.setPayTime(LocalDateTime.now());
            order.setTradeNo("MOCK" + System.currentTimeMillis());
            orderMapper.updateById(order);

            Map<String, Object> wsMsg = new HashMap<>();
            wsMsg.put("type", "ORDER_PAID");
            wsMsg.put("orderId", order.getId());
            wsMsg.put("orderNumber", order.getNumber());
            wsMsg.put("amount", order.getAmount());
            wsMsg.put("timestamp", System.currentTimeMillis());
            webSocketHandler.sendNewOrderNotification(wsMsg);

            return "<html><body><h1>模拟支付成功</h1><p>订单号: " + order.getNumber() + "</p></body></html>";
        }

        AlipayClient alipayClient = getAlipayClient();

        AlipayTradePagePayRequest request = new AlipayTradePagePayRequest();
        request.setNotifyUrl(alipayConfig.getNotifyUrl());
        request.setReturnUrl(alipayConfig.getReturnUrl());

        String bizContent = String.format(
                "{\"out_trade_no\":\"%s\",\"total_amount\":\"%.2f\",\"subject\":\"%s\",\"product_code\":\"FAST_INSTANT_TRADE_PAY\"}",
                order.getNumber(),
                order.getAmount(),
                "苍穹外卖-订单" + order.getNumber()
        );
        request.setBizContent(bizContent);

        AlipayTradePagePayResponse response = alipayClient.pageExecute(request);

        if (response.isSuccess()) {
            log.info("支付宝支付订单创建成功: {}", order.getNumber());
            return response.getBody();
        } else {
            log.error("支付宝支付订单创建失败: {} - {}", order.getNumber(), response.getMsg());
            throw new RuntimeException("支付创建失败: " + response.getMsg());
        }
    }

    @Override
    public boolean verifyCallback(Map<String, String> params) throws Exception {
        try {
            String content = AlipaySignature.getSignContent(params);
            String sign = params.get("sign");
            return AlipaySignature.rsaCertCheck(
                    content,
                    sign,
                    alipayConfig.getAlipayCertPath(),
                    alipayConfig.getCharset(),
                    alipayConfig.getSignType()
            );
        } catch (AlipayApiException e) {
            log.error("支付宝回调验签失败: {}", e.getMessage());
            return false;
        }
    }

    @Override
    @Transactional
    public String processCallback(Map<String, String> params) throws Exception {
        String tradeNo = params.get("trade_no");
        String outTradeNo = params.get("out_trade_no");
        String tradeStatus = params.get("trade_status");
        String totalAmount = params.get("total_amount");

        log.info("支付宝回调: tradeNo={}, outTradeNo={}, status={}, amount={}",
                tradeNo, outTradeNo, tradeStatus, totalAmount);

        if ("TRADE_SUCCESS".equals(tradeStatus) || "TRADE_FINISHED".equals(tradeStatus)) {
            Order order = orderMapper.selectOne(
                    new LambdaQueryWrapper<Order>().eq(Order::getNumber, outTradeNo)
            );
            if (order == null) {
                log.error("支付宝回调: 订单不存在 outTradeNo={}", outTradeNo);
                return null;
            }

            if (order.getPayTime() != null) {
                log.info("支付宝回调: 订单已处理，跳过重复回调 outTradeNo={}", outTradeNo);
                return outTradeNo;
            }

            order.setPayMethod(2);
            order.setPayTime(LocalDateTime.now());
            order.setTradeNo(tradeNo);
            orderMapper.updateById(order);

            log.info("支付宝回调: 订单支付成功 orderId={}, outTradeNo={}", order.getId(), outTradeNo);

            Map<String, Object> wsMsg = new HashMap<>();
            wsMsg.put("type", "ORDER_PAID");
            wsMsg.put("orderId", order.getId());
            wsMsg.put("orderNumber", order.getNumber());
            wsMsg.put("amount", order.getAmount());
            wsMsg.put("timestamp", System.currentTimeMillis());
            webSocketHandler.sendNewOrderNotification(wsMsg);

            return outTradeNo;
        }

        log.warn("支付宝回调: 非成功状态 tradeStatus={}", tradeStatus);
        return null;
    }

    @Override
    public boolean refundOrder(Long orderId, BigDecimal amount) throws Exception {
        AlipayClient alipayClient = getAlipayClient();

        AlipayTradeRefundRequest request = new AlipayTradeRefundRequest();
        String bizContent = String.format(
                "{\"out_trade_no\":\"%s\",\"refund_amount\":\"%.2f\",\"refund_reason\":\"用户申请退款\"}",
                "ORD" + orderId,
                amount
        );
        request.setBizContent(bizContent);

        AlipayTradeRefundResponse response = alipayClient.execute(request);

        if (response.isSuccess()) {
            log.info("支付宝退款成功: orderId={}, amount={}", orderId, amount);
            return true;
        } else {
            log.error("支付宝退款失败: {} - {}", response.getMsg(), response.getSubMsg());
            return false;
        }
    }

    @Override
    public String getPaymentFormByOrderId(Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            log.warn("订单不存在: orderId={}", orderId);
            return null;
        }
        return order.getPaymentForm();
    }

    @Override
    public Integer getPaymentStatus(Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            log.warn("订单不存在: orderId={}", orderId);
            return null;
        }
        return order.getStatus();
    }

    @Override
    public boolean checkPaymentStatus(String orderNo) {
        Order order = orderMapper.selectOne(
                new LambdaQueryWrapper<Order>().eq(Order::getNumber, orderNo));
        if (order == null) {
            log.warn("订单不存在: orderNo={}", orderNo);
            return false;
        }
        return order.getPayTime() != null;
    }
}