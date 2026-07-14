package com.sky.skyserver.service;

import com.sky.constant.OrderStatus;
import com.sky.entity.*;
import com.sky.exception.BusinessException;
import com.sky.mapper.*;
import com.sky.service.PaymentService;
import com.sky.service.impl.UserOrderServiceImpl;
import com.sky.service.OssImageService;
import com.sky.vo.user.UserOrderDetailVO;
import com.sky.vo.user.UserOrderVO;
import com.sky.websocket.OrderWebSocketHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 用户端订单服务单元测试
 * <p>
 * 测试用户核心操作：取消订单、申请退款、查询订单详情。
 * 使用 Mockito 隔离所有 Mapper 和 WebSocket 依赖。
 * </p>
 */
@ExtendWith(MockitoExtension.class)
class UserOrderServiceImplTest {

    @Mock
    private OrderMapper orderMapper;

    @Mock
    private OrderDetailMapper orderDetailMapper;

    @Mock
    private ShoppingCartMapper shoppingCartMapper;

    @Mock
    private AddressBookMapper addressBookMapper;

    @Mock
    private UserMapper userMapper;

    @Mock
    private DishMapper dishMapper;

    @Mock
    private SetmealMapper setmealMapper;

    @Mock
    private OrderWebSocketHandler orderWebSocketHandler;

    @Mock
    private ReviewMapper reviewMapper;

    @Mock
    private UserCouponMapper userCouponMapper;

    @Mock
    private CouponMapper couponMapper;

    @Mock
    private PaymentService paymentService;

    @Mock
    private OssImageService ossImageService;

    @InjectMocks
    private UserOrderServiceImpl userOrderService;

    private Order pendingOrder;
    private Order completedOrder;
    private Order cancelledOrder;
    private Order otherUserOrder;

    private static final Long USER_ID = 100L;
    private static final Long OTHER_USER_ID = 200L;

    @BeforeEach
    void setUp() {
        pendingOrder = createOrder(1L, OrderStatus.PENDING.getCode(), USER_ID);
        completedOrder = createOrder(2L, OrderStatus.COMPLETED.getCode(), USER_ID);
        cancelledOrder = createOrder(3L, OrderStatus.CANCELLED.getCode(), USER_ID);
        otherUserOrder = createOrder(4L, OrderStatus.PENDING.getCode(), OTHER_USER_ID);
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

    // ==================== 取消订单 ====================

    @Nested
    class CancelOrder {

        @Test
        void shouldSucceed_WhenOrderIsPending() {
            OrderDetail detail = new OrderDetail();
            detail.setOrderId(pendingOrder.getId());
            detail.setDishId(10L);
            detail.setNumber(2);
            when(orderMapper.selectById(pendingOrder.getId())).thenReturn(pendingOrder);
            when(orderDetailMapper.selectList(any())).thenReturn(List.of(detail));

            userOrderService.cancelOrder(USER_ID, pendingOrder.getId());

            assertEquals(OrderStatus.CANCELLED.getCode(), pendingOrder.getStatus());
            assertEquals("用户取消", pendingOrder.getCancelReason());
            verify(orderMapper).updateById(pendingOrder);
            verify(dishMapper).restoreStock(10L, 2);
            verify(orderWebSocketHandler).sendOrderCancelNotification(anyMap());
        }

        @Test
        void shouldThrowException_WhenOrderNotFound() {
            when(orderMapper.selectById(999L)).thenReturn(null);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> userOrderService.cancelOrder(USER_ID, 999L));
            assertEquals("订单不存在", ex.getMessage());
            verify(orderMapper, never()).updateById(any(Order.class));
        }

        @Test
        void shouldThrowException_WhenOrderBelongsToOtherUser() {
            when(orderMapper.selectById(otherUserOrder.getId())).thenReturn(otherUserOrder);

            assertThrows(BusinessException.class,
                    () -> userOrderService.cancelOrder(USER_ID, otherUserOrder.getId()));
            verify(orderMapper, never()).updateById(any(Order.class));
        }

        @Test
        void shouldThrowException_WhenOrderIsNotPending() {
            when(orderMapper.selectById(completedOrder.getId())).thenReturn(completedOrder);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> userOrderService.cancelOrder(USER_ID, completedOrder.getId()));
            assertEquals("只能取消待接单的订单", ex.getMessage());
            verify(orderMapper, never()).updateById(any(Order.class));
        }
    }

    // ==================== 申请退款 ====================

    @Nested
    class ApplyRefund {

        @Test
        void shouldSucceed_WhenOrderIsCompleted() {
            when(orderMapper.selectById(completedOrder.getId())).thenReturn(completedOrder);

            userOrderService.applyRefund(USER_ID, completedOrder.getId(), "菜品质量问题", null);

            assertEquals(Integer.valueOf(0), completedOrder.getRefundStatus());
            assertEquals("菜品质量问题", completedOrder.getRefundReason());
            verify(orderMapper).updateById(completedOrder);
            verify(orderWebSocketHandler).sendOrderStatusChange(eq(USER_ID), anyMap());
        }

        @Test
        void shouldThrowException_WhenOrderNotFound() {
            when(orderMapper.selectById(999L)).thenReturn(null);

            assertThrows(BusinessException.class,
                    () -> userOrderService.applyRefund(USER_ID, 999L, "原因", null));
            verify(orderMapper, never()).updateById(any(Order.class));
        }

        @Test
        void shouldThrowException_WhenOrderBelongsToOtherUser() {
            when(orderMapper.selectById(otherUserOrder.getId())).thenReturn(otherUserOrder);

            assertThrows(BusinessException.class,
                    () -> userOrderService.applyRefund(USER_ID, otherUserOrder.getId(), "原因", null));
            verify(orderMapper, never()).updateById(any(Order.class));
        }

        @Test
        void shouldThrowException_WhenOrderIsCancelled() {
            when(orderMapper.selectById(cancelledOrder.getId())).thenReturn(cancelledOrder);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> userOrderService.applyRefund(USER_ID, cancelledOrder.getId(), "原因", null));
            assertEquals("已取消的订单不可申请退款", ex.getMessage());
            verify(orderMapper, never()).updateById(any(Order.class));
        }

        @Test
        void shouldThrowException_WhenOrderIsPending() {
            when(orderMapper.selectById(pendingOrder.getId())).thenReturn(pendingOrder);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> userOrderService.applyRefund(USER_ID, pendingOrder.getId(), "原因", null));
            assertEquals("待付款订单请直接取消", ex.getMessage());
            verify(orderMapper, never()).updateById(any(Order.class));
        }

        @Test
        void shouldThrowException_WhenRefundAlreadyExists() {
            Order normalOrder = createOrder(5L, OrderStatus.COMPLETED.getCode(), USER_ID);
            // 初始状态：refundStatus 为 null，无退款记录
            when(orderMapper.selectById(5L)).thenReturn(normalOrder);

            // 第一次申请正常
            userOrderService.applyRefund(USER_ID, 5L, "原因", null);
            assertEquals(Integer.valueOf(0), normalOrder.getRefundStatus());
            verify(orderMapper).updateById(normalOrder);

            // 第二次申请应抛出异常（因为 refundStatus 已经是 0）
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> userOrderService.applyRefund(USER_ID, 5L, "原因", null));
            assertEquals("该订单已有退款申请，请勿重复提交", ex.getMessage());
        }

        @Test
        void shouldThrowException_WhenReasonIsEmpty() {
            when(orderMapper.selectById(completedOrder.getId())).thenReturn(completedOrder);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> userOrderService.applyRefund(USER_ID, completedOrder.getId(), "  ", null));
            assertEquals("请填写退款原因", ex.getMessage());
            verify(orderMapper, never()).updateById(any(Order.class));
        }
    }

    // ==================== 查询订单详情 ====================

    @Nested
    class GetOrderDetail {

        @Test
        void shouldReturnOrderVO_WhenOrderExistsAndBelongsToUser() {
            when(orderMapper.selectById(pendingOrder.getId())).thenReturn(pendingOrder);
            when(orderDetailMapper.selectList(any())).thenReturn(List.of());
            when(reviewMapper.selectOne(any())).thenReturn(null);

            UserOrderVO result = userOrderService.getOrderDetail(USER_ID, pendingOrder.getId());

            assertNotNull(result);
            assertEquals(pendingOrder.getId(), result.getId());
            assertEquals("待接单", result.getStatusText());
            verify(orderMapper).selectById(pendingOrder.getId());
        }

        @Test
        void shouldThrowException_WhenOrderNotFound() {
            when(orderMapper.selectById(999L)).thenReturn(null);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> userOrderService.getOrderDetail(USER_ID, 999L));
            assertEquals("订单不存在", ex.getMessage());
        }

        @Test
        void shouldThrowException_WhenOrderBelongsToOtherUser() {
            when(orderMapper.selectById(otherUserOrder.getId())).thenReturn(otherUserOrder);

            assertThrows(BusinessException.class,
                    () -> userOrderService.getOrderDetail(USER_ID, otherUserOrder.getId()));
        }

        @Test
        void shouldIncludeOrderDetails_WhenOrderHasItems() {
            OrderDetail detail = new OrderDetail();
            detail.setId(1L);
            detail.setName("宫保鸡丁");
            detail.setDishFlavor("微辣");
            detail.setNumber(1);
            detail.setAmount(BigDecimal.valueOf(38));

            when(orderMapper.selectById(pendingOrder.getId())).thenReturn(pendingOrder);
            when(orderDetailMapper.selectList(any())).thenReturn(List.of(detail));
            when(reviewMapper.selectOne(any())).thenReturn(null);
            when(ossImageService.convertUrl(any())).thenReturn("http://oss.url/image.jpg");

            UserOrderVO result = userOrderService.getOrderDetail(USER_ID, pendingOrder.getId());

            assertEquals(1, result.getDetails().size());
            UserOrderDetailVO detailVO = result.getDetails().get(0);
            assertEquals("宫保鸡丁", detailVO.getName());
            assertEquals("微辣", detailVO.getDishFlavor());
        }
    }
}