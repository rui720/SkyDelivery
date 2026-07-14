package com.sky.mq;

import com.sky.config.RabbitMQConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * 订单消息生产者
 * <p>
 * 订单创建、支付成功等事件发生后，发送消息到 RabbitMQ 进行异步处理。
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderMessageProducer {

    private final RabbitTemplate rabbitTemplate;

    /**
     * 发送订单通知（WebSocket 推送等）
     */
    public void sendOrderNotification(OrderMessage message) {
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.ORDER_EXCHANGE,
                    RabbitMQConfig.ORDER_NOTIFICATION_KEY,
                    message
            );
            log.debug("订单通知消息已发送: orderId={}, type={}", message.getOrderId(), message.getType());
        } catch (Exception e) {
            log.error("发送订单通知消息失败: {}", e.getMessage());
        }
    }

    /**
     * 发送订单创建消息（触发延迟队列，用于超时检测）
     */
    public void sendOrderCreated(OrderMessage message) {
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.ORDER_EXCHANGE,
                    "order.created",
                    message
            );
            log.debug("订单创建消息已发送（延迟超时检测）: orderId={}", message.getOrderId());
        } catch (Exception e) {
            log.error("发送订单创建消息失败: {}", e.getMessage());
        }
    }
}