package com.sky.skyserver.service;

import com.sky.constant.OrderStatus;
import com.sky.entity.Order;
import com.sky.entity.OrderDetail;
import com.sky.exception.BusinessException;
import com.sky.mapper.OrderDetailMapper;
import com.sky.mapper.OrderMapper;
import com.sky.service.impl.OrderServiceImpl;
import com.sky.vo.order.OrderStatusVO;
import com.sky.websocket.OrderWebSocketHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 管理端订单服务单元测试
 * <p>
 * 测试订单状态流转核心逻辑：接单、拒单、备餐完成、开始配送、完成配送、退款审核。
 * 使用 Mockito 隔离 Mapper 层和 WebSocket 推送，只验证 Service 层业务逻辑。
 * </p>
 */
@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock
    private OrderMapper orderMapper;

    @Mock
    private OrderDetailMapper orderDetailMapper;

    @Mock
    private OrderWebSocketHandler webSocketHandler;

    private OrderServiceImpl orderService;

    private Order pendingOrder;
    private Order cookingOrder;
    private Order pickupOrder;
    private Order deliveringOrder;
    private Order completedOrder;
    private Order cancelledOrder;
    private Order refundRequestedOrder;

    @BeforeEach
    void setUp() {
        orderService = new OrderServiceImpl();

        // 手动注入所有依赖（包括 ServiceImpl 父类的 baseMapper）
        setField(orderService, "ordersMapper", orderMapper);
        setField(orderService, "orderDetailMapper", orderDetailMapper);
        setField(orderService, "webSocketHandler", webSocketHandler);
        setField(orderService, "baseMapper", orderMapper);

        pendingOrder = createOrder(1L, OrderStatus.PENDING.getCode(), 100L);
        cookingOrder = createOrder(2L, OrderStatus.COOKING.getCode(), 100L);
        pickupOrder = createOrder(3L, OrderStatus.PICKUP.getCode(), 100L);
        deliveringOrder = createOrder(4L, OrderStatus.DELIVERING.getCode(), 100L);
        completedOrder = createOrder(5L, OrderStatus.COMPLETED.getCode(), 100L);
        cancelledOrder = createOrder(6L, OrderStatus.CANCELLED.getCode(), 100L);
        refundRequestedOrder = createOrder(7L, OrderStatus.COMPLETED.getCode(), 100L);
        refundRequestedOrder.setRefundStatus(0);
    }

    private void setField(Object target, String fieldName, Object value) {
        try {
            // 遍历类层级查找字段（处理父类字段如 ServiceImpl.baseMapper）
            java.lang.reflect.Field field = null;
            for (Class<?> clazz = target.getClass(); clazz != null; clazz = clazz.getSuperclass()) {
                try {
                    field = clazz.getDeclaredField(fieldName);
                    break;
                } catch (NoSuchFieldException e) {
                    // 继续找父类
                }
            }
            if (field == null) {
                throw new NoSuchFieldException(fieldName + " not found in " + target.getClass().getName());
            }
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception e) {
            throw new RuntimeException("Failed to set field " + fieldName, e);
        }
    }

    private Order createOrder(Long id, Integer status, Long userId) {
        Order order = new Order();
        order.setId(id);
        order.setStatus(status);
        order.setUserId(userId);
        order.setNumber("ORD" + id);
        order.setAmount(BigDecimal.valueOf(100));
        order.setOrderTime(LocalDateTime.now());
        return order;
    }

    // ==================== 接单 ====================

    @Nested
    class AcceptOrder {

        @Test
        void shouldSucceed_WhenOrderIsPending() {
            when(orderMapper.selectById(pendingOrder.getId())).thenReturn(pendingOrder);

            orderService.acceptOrder(pendingOrder.getId());

            assertEquals(OrderStatus.COOKING.getCode(), pendingOrder.getStatus());
            verify(orderMapper).updateById(pendingOrder);
            verify(webSocketHandler).sendOrderStatusChange(eq(100L), anyMap());
        }

        @Test
        void shouldThrowException_WhenOrderNotFound() {
            when(orderMapper.selectById(999L)).thenReturn(null);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> orderService.acceptOrder(999L));
            assertEquals("订单不存在", ex.getMessage());
            verify(orderMapper, never()).updateById(any(Order.class));
            verifyNoInteractions(webSocketHandler);
        }

        @Test
        void shouldThrowException_WhenOrderIsNotPending() {
            when(orderMapper.selectById(cookingOrder.getId())).thenReturn(cookingOrder);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> orderService.acceptOrder(cookingOrder.getId()));
            assertEquals("订单状态不正确，无法接单", ex.getMessage());
            verify(orderMapper, never()).updateById(any(Order.class));
            verifyNoInteractions(webSocketHandler);
        }
    }

    // ==================== 拒单 ====================

    @Nested
    class RejectOrder {

        @Test
        void shouldSucceed_WhenOrderIsPending() {
            when(orderMapper.selectById(pendingOrder.getId())).thenReturn(pendingOrder);

            orderService.rejectOrder(pendingOrder.getId(), "食材不足");

            assertEquals(OrderStatus.CANCELLED.getCode(), pendingOrder.getStatus());
            assertEquals("食材不足", pendingOrder.getRejectionReason());
            verify(orderMapper).updateById(pendingOrder);
            verify(webSocketHandler).sendOrderStatusChange(eq(100L), anyMap());
        }

        @Test
        void shouldThrowException_WhenOrderNotFound() {
            when(orderMapper.selectById(999L)).thenReturn(null);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> orderService.rejectOrder(999L, "原因"));
            assertEquals("订单不存在", ex.getMessage());
            verify(orderMapper, never()).updateById(any(Order.class));
            verifyNoInteractions(webSocketHandler);
        }

        @Test
        void shouldThrowException_WhenOrderIsNotPending() {
            when(orderMapper.selectById(cookingOrder.getId())).thenReturn(cookingOrder);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> orderService.rejectOrder(cookingOrder.getId(), "原因"));
            assertEquals("订单状态不正确，无法拒单", ex.getMessage());
            verify(orderMapper, never()).updateById(any(Order.class));
            verifyNoInteractions(webSocketHandler);
        }
    }

    // ==================== 备餐完成 ====================

    @Nested
    class CompleteCooking {

        @Test
        void shouldSucceed_WhenOrderIsCooking() {
            when(orderMapper.selectById(cookingOrder.getId())).thenReturn(cookingOrder);

            orderService.completeCooking(cookingOrder.getId());

            assertEquals(OrderStatus.PICKUP.getCode(), cookingOrder.getStatus());
            verify(orderMapper).updateById(cookingOrder);
            verify(webSocketHandler).sendOrderStatusChange(eq(100L), anyMap());
            verify(webSocketHandler).sendNewOrderToRider(anyMap());
        }

        @Test
        void shouldThrowException_WhenOrderNotFound() {
            when(orderMapper.selectById(999L)).thenReturn(null);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> orderService.completeCooking(999L));
            assertEquals("订单不存在", ex.getMessage());
            verify(orderMapper, never()).updateById(any(Order.class));
            verifyNoInteractions(webSocketHandler);
        }

        @Test
        void shouldThrowException_WhenOrderIsNotCooking() {
            when(orderMapper.selectById(pendingOrder.getId())).thenReturn(pendingOrder);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> orderService.completeCooking(pendingOrder.getId()));
            assertEquals("订单状态不正确，无法完成备餐", ex.getMessage());
            verify(orderMapper, never()).updateById(any(Order.class));
            verifyNoInteractions(webSocketHandler);
        }
    }

    // ==================== 开始配送 ====================

    @Nested
    class StartDelivery {

        @Test
        void shouldSucceed_WhenOrderIsPickup() {
            when(orderMapper.selectById(pickupOrder.getId())).thenReturn(pickupOrder);

            orderService.startDelivery(pickupOrder.getId());

            assertEquals(OrderStatus.DELIVERING.getCode(), pickupOrder.getStatus());
            verify(orderMapper).updateById(pickupOrder);
        }

        @Test
        void shouldThrowException_WhenOrderNotFound() {
            when(orderMapper.selectById(999L)).thenReturn(null);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> orderService.startDelivery(999L));
            assertEquals("订单不存在", ex.getMessage());
            verify(orderMapper, never()).updateById(any(Order.class));
            verifyNoInteractions(webSocketHandler);
        }

        @Test
        void shouldThrowException_WhenOrderIsNotPickup() {
            when(orderMapper.selectById(cookingOrder.getId())).thenReturn(cookingOrder);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> orderService.startDelivery(cookingOrder.getId()));
            assertEquals("订单状态不正确，无法开始配送", ex.getMessage());
            verify(orderMapper, never()).updateById(any(Order.class));
            verifyNoInteractions(webSocketHandler);
        }
    }

    // ==================== 完成配送 ====================

    @Nested
    class CompleteDelivery {

        @Test
        void shouldSucceed_WhenOrderIsDelivering() {
            when(orderMapper.selectById(deliveringOrder.getId())).thenReturn(deliveringOrder);

            orderService.completeDelivery(deliveringOrder.getId());

            assertEquals(OrderStatus.COMPLETED.getCode(), deliveringOrder.getStatus());
            assertNotNull(deliveringOrder.getCheckoutTime());
            verify(orderMapper).updateById(deliveringOrder);
        }

        @Test
        void shouldThrowException_WhenOrderNotFound() {
            when(orderMapper.selectById(999L)).thenReturn(null);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> orderService.completeDelivery(999L));
            assertEquals("订单不存在", ex.getMessage());
            verify(orderMapper, never()).updateById(any(Order.class));
        }

        @Test
        void shouldThrowException_WhenOrderIsNotDelivering() {
            when(orderMapper.selectById(pickupOrder.getId())).thenReturn(pickupOrder);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> orderService.completeDelivery(pickupOrder.getId()));
            assertEquals("订单状态不正确，无法完成配送", ex.getMessage());
            verify(orderMapper, never()).updateById(any(Order.class));
        }
    }

    // ==================== 审核退款 ====================

    @Nested
    class ApproveRefund {

        @Test
        void shouldSucceed_WhenRefundIsPending() {
            when(orderMapper.selectById(refundRequestedOrder.getId())).thenReturn(refundRequestedOrder);

            orderService.approveRefund(refundRequestedOrder.getId());

            assertEquals(Integer.valueOf(1), refundRequestedOrder.getRefundStatus());
            assertEquals(OrderStatus.CANCELLED.getCode(), refundRequestedOrder.getStatus());
            verify(orderMapper).updateById(refundRequestedOrder);
        }

        @Test
        void shouldThrowException_WhenOrderNotFound() {
            when(orderMapper.selectById(999L)).thenReturn(null);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> orderService.approveRefund(999L));
            assertEquals("订单不存在", ex.getMessage());
            verify(orderMapper, never()).updateById(any(Order.class));
        }

        @Test
        void shouldThrowException_WhenNoRefundRequest() {
            when(orderMapper.selectById(completedOrder.getId())).thenReturn(completedOrder);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> orderService.approveRefund(completedOrder.getId()));
            assertEquals("订单无待审核的退款申请", ex.getMessage());
            verify(orderMapper, never()).updateById(any(Order.class));
        }

        @Test
        void shouldThrowException_WhenRefundAlreadyProcessed() {
            refundRequestedOrder.setRefundStatus(1);
            when(orderMapper.selectById(refundRequestedOrder.getId())).thenReturn(refundRequestedOrder);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> orderService.approveRefund(refundRequestedOrder.getId()));
            assertEquals("订单无待审核的退款申请", ex.getMessage());
            verify(orderMapper, never()).updateById(any(Order.class));
        }
    }

    // ==================== 拒绝退款 ====================

    @Nested
    class RejectRefund {

        @Test
        void shouldSucceed_WhenRefundIsPending() {
            when(orderMapper.selectById(refundRequestedOrder.getId())).thenReturn(refundRequestedOrder);

            orderService.rejectRefund(refundRequestedOrder.getId(), "证据不足");

            assertEquals(Integer.valueOf(2), refundRequestedOrder.getRefundStatus());
            verify(orderMapper).updateById(refundRequestedOrder);
        }

        @Test
        void shouldThrowException_WhenOrderNotFound() {
            when(orderMapper.selectById(999L)).thenReturn(null);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> orderService.rejectRefund(999L, "原因"));
            assertEquals("订单不存在", ex.getMessage());
            verify(orderMapper, never()).updateById(any(Order.class));
        }

        @Test
        void shouldThrowException_WhenNoRefundRequest() {
            when(orderMapper.selectById(completedOrder.getId())).thenReturn(completedOrder);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> orderService.rejectRefund(completedOrder.getId(), "原因"));
            assertEquals("订单无待审核的退款申请", ex.getMessage());
            verify(orderMapper, never()).updateById(any(Order.class));
        }
    }

    // ==================== 订单状态统计 ====================

    @Nested
    class GetOrderStatusStatistics {

        @Test
        void shouldCallMapper_WhenWithin24hIsTrue() {
            OrderStatusVO vo = new OrderStatusVO();
            vo.setPending(5);
            vo.setCooking(3);
            when(orderMapper.getOrderStatusStatistics(true)).thenReturn(vo);

            OrderStatusVO result = orderService.getOrderStatusStatistics(true);

            assertNotNull(result);
            assertEquals(5, result.getPending());
            assertEquals(3, result.getCooking());
            verify(orderMapper).getOrderStatusStatistics(true);
        }

        @Test
        void shouldCallMapper_WhenWithin24hIsFalse() {
            OrderStatusVO vo = new OrderStatusVO();
            when(orderMapper.getOrderStatusStatistics(false)).thenReturn(vo);

            OrderStatusVO result = orderService.getOrderStatusStatistics(false);

            assertNotNull(result);
            verify(orderMapper).getOrderStatusStatistics(false);
        }
    }

    // ==================== 订单状态文字转换 ====================

    @Nested
    class ConvertOrderStatus {

        @Test
        void shouldReturnCorrectTextForAllStatuses() {
            assertEquals("待接单", orderService.convertOrderStatus(OrderStatus.PENDING.getCode()));
            assertEquals("备餐中", orderService.convertOrderStatus(OrderStatus.COOKING.getCode()));
            assertEquals("待取餐", orderService.convertOrderStatus(OrderStatus.PICKUP.getCode()));
            assertEquals("派送中", orderService.convertOrderStatus(OrderStatus.DELIVERING.getCode()));
            assertEquals("已完成", orderService.convertOrderStatus(OrderStatus.COMPLETED.getCode()));
            assertEquals("已取消", orderService.convertOrderStatus(OrderStatus.CANCELLED.getCode()));
        }

        @Test
        void shouldReturnUnknown_WhenStatusIsInvalid() {
            assertEquals("未知", orderService.convertOrderStatus(999));
        }

        @Test
        void shouldReturnUnknown_WhenStatusIsNull() {
            assertEquals("未知", orderService.convertOrderStatus(null));
        }
    }

    // ==================== 支付方式文字转换 ====================

    @Nested
    class ConvertPayMethod {

        @Test
        void shouldReturnCorrectText() {
            assertEquals("微信支付", orderService.convertPayMethod(1));
            assertEquals("支付宝支付", orderService.convertPayMethod(2));
        }

        @Test
        void shouldReturnUnknown_WhenPayMethodIsInvalid() {
            assertEquals("未知", orderService.convertPayMethod(999));
        }

        @Test
        void shouldReturnUnknown_WhenPayMethodIsNull() {
            assertEquals("未知", orderService.convertPayMethod(null));
        }
    }
}