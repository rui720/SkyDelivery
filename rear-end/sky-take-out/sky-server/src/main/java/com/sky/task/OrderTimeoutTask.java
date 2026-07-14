package com.sky.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.sky.constant.OrderStatus;
import com.sky.entity.Order;
import com.sky.mapper.OrderMapper;
import com.sky.websocket.OrderWebSocketHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 订单超时定时任务
 * <p>
 * 定时扫描未支付订单，超过支付时间自动取消订单；
 * 同时处理配送中超时订单的自动处理逻辑。
 * </p>
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class OrderTimeoutTask {

    private final OrderMapper orderMapper;
    private final OrderWebSocketHandler webSocketHandler;

    @Scheduled(fixedRate = 60000)
    public void cancelTimeoutOrders() {
        LocalDateTime timeout = LocalDateTime.now().minusMinutes(15);

        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Order::getStatus, OrderStatus.PENDING.getCode())
                .lt(Order::getOrderTime, timeout);

        List<Order> timeoutOrders = orderMapper.selectList(wrapper);

        if (timeoutOrders.isEmpty()) {
            return;
        }

        LambdaUpdateWrapper<Order> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(Order::getStatus, OrderStatus.PENDING.getCode())
                .lt(Order::getOrderTime, timeout)
                .set(Order::getStatus, OrderStatus.CANCELLED.getCode())
                .set(Order::getCancelReason, "订单超时，系统自动取消");

        orderMapper.update(null, updateWrapper);

        for (Order order : timeoutOrders) {
            webSocketHandler.sendOrderStatusChange(order.getUserId(), Map.of(
                    "orderId", order.getId(),
                    "status", OrderStatus.CANCELLED.getCode(),
                    "statusText", "订单超时，系统自动取消"
            ));
        }

        log.info("自动取消超时订单 {} 笔", timeoutOrders.size());
    }
}
