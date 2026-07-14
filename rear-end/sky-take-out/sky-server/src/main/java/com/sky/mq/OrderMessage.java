package com.sky.mq;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 订单消息体
 * <p>
 * 通过 RabbitMQ 传递的订单事件消息，用于异步处理通知、超时取消等。
 * </p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 消息类型：order.created / order.paid / order.cancelled */
    private String type;

    /** 订单 ID */
    private Long orderId;

    /** 订单编号 */
    private String orderNumber;

    /** 用户 ID */
    private Long userId;

    /** 订单金额 */
    private BigDecimal amount;

    /** 订单状态 */
    private Integer status;

    /** 时间戳 */
    private Long timestamp;
}