package com.sky.mq;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sky.config.RabbitMQConfig;
import com.sky.websocket.OrderWebSocketHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 订单消息消费者
 * <p>
 * 监听 RabbitMQ 队列，处理订单通知推送、超时取消等异步任务。
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderMessageConsumer {

    private final OrderWebSocketHandler webSocketHandler;
    private final ObjectMapper objectMapper;

    /**
     * 处理订单通知（WebSocket 推送订单状态给管理端/用户端）
     */
    @RabbitListener(queues = RabbitMQConfig.ORDER_NOTIFICATION_QUEUE)
    public void handleOrderNotification(OrderMessage message) {
        try {
            log.info("收到订单通知消息: orderId={}, type={}", message.getOrderId(), message.getType());

            Map<String, Object> wsMsg = new HashMap<>();
            wsMsg.put("type", message.getType());
            wsMsg.put("orderId", message.getOrderId());
            wsMsg.put("orderNumber", message.getOrderNumber());
            wsMsg.put("amount", message.getAmount());
            wsMsg.put("status", message.getStatus());
            wsMsg.put("timestamp", message.getTimestamp());

            webSocketHandler.sendNewOrderNotification(wsMsg);
        } catch (Exception e) {
            log.error("处理订单通知消息失败: {}", e.getMessage());
        }
    }

    /**
     * 处理订单超时（死信队列，订单创建15分钟后未支付则自动取消）
     */
    @RabbitListener(queues = RabbitMQConfig.ORDER_TIMEOUT_QUEUE)
    public void handleOrderTimeout(OrderMessage message) {
        try {
            log.info("收到订单超时消息: orderId={}, orderNumber={}", message.getOrderId(), message.getOrderNumber());
            // 实际超时取消逻辑由 OrderTimeoutTask 或 OrderService 处理
            // 此处仅记录日志并推送通知，具体取消操作由业务层完成
            log.warn("订单超时待处理: orderId={}", message.getOrderId());
        } catch (Exception e) {
            log.error("处理订单超时消息失败: {}", e.getMessage());
        }
    }
}