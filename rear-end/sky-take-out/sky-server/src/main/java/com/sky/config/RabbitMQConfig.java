package com.sky.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

/**
 * RabbitMQ 消息队列配置
 * <p>
 * 定义订单相关消息的交换机、队列和绑定关系。
 * 支持延迟队列（TTL + DLQ）实现订单超时自动取消。
 * </p>
 */
@Configuration
public class RabbitMQConfig {

    /** 订单主题交换机 */
    public static final String ORDER_EXCHANGE = "order.topic.exchange";

    /** 订单通知队列（WebSocket 推送等） */
    public static final String ORDER_NOTIFICATION_QUEUE = "order.notification.queue";
    /** 订单通知路由键 */
    public static final String ORDER_NOTIFICATION_KEY = "order.notification";

    /** 订单超时延迟队列（消息在此存活15分钟后进入死信队列） */
    public static final String ORDER_DELAY_QUEUE = "order.delay.queue";
    /** 订单超时死信队列 */
    public static final String ORDER_TIMEOUT_QUEUE = "order.timeout.queue";
    /** 订单超时死信交换机 */
    private static final String ORDER_DLX = "order.dlx.exchange";
    /** 订单超时路由键 */
    public static final String ORDER_TIMEOUT_KEY = "order.timeout";

    /** 延迟时间：15分钟（毫秒） */
    public static final long DELAY_TTL = 15 * 60 * 1000L;

    // ==================== 交换机 ====================

    @Bean
    public TopicExchange orderExchange() {
        return ExchangeBuilder.topicExchange(ORDER_EXCHANGE).durable(true).build();
    }

    @Bean
    public DirectExchange orderDlx() {
        return ExchangeBuilder.directExchange(ORDER_DLX).durable(true).build();
    }

    // ==================== 队列 ====================

    /** 订单通知队列 */
    @Bean
    public Queue orderNotificationQueue() {
        return QueueBuilder.durable(ORDER_NOTIFICATION_QUEUE).build();
    }

    /** 订单超时延迟队列（TTL 15分钟，到期转入死信队列） */
    @Bean
    public Queue orderDelayQueue() {
        Map<String, Object> args = new HashMap<>();
        args.put("x-dead-letter-exchange", ORDER_DLX);
        args.put("x-dead-letter-routing-key", ORDER_TIMEOUT_KEY);
        args.put("x-message-ttl", DELAY_TTL);
        return QueueBuilder.durable(ORDER_DELAY_QUEUE).withArguments(args).build();
    }

    /** 订单超时死信队列 */
    @Bean
    public Queue orderTimeoutQueue() {
        return QueueBuilder.durable(ORDER_TIMEOUT_QUEUE).build();
    }

    // ==================== 绑定 ====================

    @Bean
    public Binding orderNotificationBinding() {
        return BindingBuilder.bind(orderNotificationQueue())
                .to(orderExchange()).with(ORDER_NOTIFICATION_KEY);
    }

    @Bean
    public Binding orderDelayBinding() {
        return BindingBuilder.bind(orderDelayQueue())
                .to(orderExchange()).with("order.created");
    }

    @Bean
    public Binding orderTimeoutBinding() {
        return BindingBuilder.bind(orderTimeoutQueue())
                .to(orderDlx()).with(ORDER_TIMEOUT_KEY);
    }
}