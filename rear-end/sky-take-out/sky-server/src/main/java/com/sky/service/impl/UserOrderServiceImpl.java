package com.sky.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sky.constant.OrderStatus;
import com.sky.entity.*;
import com.sky.mapper.*;
import com.sky.service.PaymentService;
import com.sky.service.UserOrderService;
import com.sky.util.DesensitizeUtil;
import com.sky.vo.user.OrderReviewVO;
import com.sky.vo.user.UserOrderDetailVO;
import com.sky.vo.user.UserOrderSubmitDTO;
import com.sky.vo.user.UserOrderVO;
import com.sky.mq.OrderMessage;
import com.sky.mq.OrderMessageProducer;
import com.sky.websocket.OrderWebSocketHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import com.sky.exception.BusinessException;
import com.sky.service.OssImageService;

/**
 * 用户端订单服务实现
 * <p>
 * 实现 C 端用户订单管理：下单、取消订单、查看订单列表/详情、再来一单。
 * 涉及 {@link OrderMapper}、{@link ShoppingCartMapper}、{@link PaymentService} 等多模块协作。
 * 通过 {@link OrderWebSocketHandler} 推送新订单通知。
 * </p>
 */
@Service
@Slf4j
public class UserOrderServiceImpl implements UserOrderService {

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private OrderDetailMapper orderDetailMapper;

    @Autowired
    private ShoppingCartMapper shoppingCartMapper;

    @Autowired
    private AddressBookMapper addressBookMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private DishMapper dishMapper;

    @Autowired
    private SetmealMapper setmealMapper;

    @Autowired
    private OrderWebSocketHandler orderWebSocketHandler;

    @Autowired
    private ReviewMapper reviewMapper;

    @Autowired
    private UserCouponMapper userCouponMapper;

    @Autowired
    private CouponMapper couponMapper;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private OssImageService ossImageService;

    @Autowired
    private OrderMessageProducer orderMessageProducer;

    @Override
    public Page<UserOrderVO> getOrderList(Long userId, Integer page, Integer pageSize, Integer status) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Order::getUserId, userId);
        if (status != null) {
            wrapper.eq(Order::getStatus, status);
        }
        wrapper.orderByDesc(Order::getOrderTime);

        Page<Order> orderPage = new Page<>(page, pageSize);
        orderPage = orderMapper.selectPage(orderPage, wrapper);

        List<Long> orderIds = orderPage.getRecords().stream()
                .map(Order::getId)
                .collect(Collectors.toList());

        Map<Long, List<OrderDetail>> detailMap = Map.of();
        if (!orderIds.isEmpty()) {
            LambdaQueryWrapper<OrderDetail> detailWrapper = new LambdaQueryWrapper<>();
            detailWrapper.in(OrderDetail::getOrderId, orderIds);
            List<OrderDetail> allDetails = orderDetailMapper.selectList(detailWrapper);
            detailMap = allDetails.stream()
                    .collect(Collectors.groupingBy(OrderDetail::getOrderId));
        }

        Map<Long, List<OrderDetail>> finalDetailMap = detailMap;

        Map<Long, Review> reviewMap = Map.of();
        if (!orderIds.isEmpty()) {
            LambdaQueryWrapper<Review> reviewWrapper = new LambdaQueryWrapper<>();
            reviewWrapper.in(Review::getOrderId, orderIds);
            List<Review> reviews = reviewMapper.selectList(reviewWrapper);
            reviewMap = reviews.stream().collect(Collectors.toMap(Review::getOrderId, r -> r, (a, b) -> a));
        }

        Map<Long, Review> finalReviewMap = reviewMap;
        Page<UserOrderVO> result = new Page<>(orderPage.getCurrent(), orderPage.getSize(), orderPage.getTotal());
        result.setRecords(orderPage.getRecords().stream().map(order -> toVO(order, finalDetailMap.getOrDefault(order.getId(), List.of()), finalReviewMap.get(order.getId()))).collect(Collectors.toList()));
        return result;
    }

    @Override
    public UserOrderVO getOrderDetail(Long userId, Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException("订单不存在");
        }

        LambdaQueryWrapper<OrderDetail> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OrderDetail::getOrderId, orderId);
        List<OrderDetail> details = orderDetailMapper.selectList(wrapper);

        LambdaQueryWrapper<Review> reviewWrapper = new LambdaQueryWrapper<>();
        reviewWrapper.eq(Review::getOrderId, orderId);
        Review review = reviewMapper.selectOne(reviewWrapper);

        return toVO(order, details, review);
    }

    @Override
    @Transactional
    public Long submitOrder(Long userId, UserOrderSubmitDTO dto) {
        User user = userMapper.selectById(userId);

        AddressBook addressBook = null;
        if (dto.getAddressBookId() != null) {
            addressBook = addressBookMapper.selectById(dto.getAddressBookId());
        }

        Order order = new Order();
        order.setNumber(generateOrderNumber());
        order.setUserId(userId);
        order.setAddressBookId(dto.getAddressBookId());
        order.setOrderTime(LocalDateTime.now());
        order.setCheckoutTime(LocalDateTime.now());
        order.setPayMethod(dto.getPayMethod());
        order.setRemark(dto.getRemark());
        order.setStatus(OrderStatus.PENDING.getCode());

        if (addressBook != null) {
            order.setConsignee(addressBook.getConsignee());
            order.setPhone(addressBook.getPhone());
            String address = "";
            if (addressBook.getProvinceName() != null) address += addressBook.getProvinceName();
            if (addressBook.getCityName() != null) address += addressBook.getCityName();
            if (addressBook.getDistrictName() != null) address += addressBook.getDistrictName();
            if (addressBook.getDetail() != null) address += addressBook.getDetail();
            order.setAddress(address);
        } else {
            if (dto.getConsignee() != null) order.setConsignee(dto.getConsignee());
            if (dto.getPhone() != null) order.setPhone(dto.getPhone());
            if (dto.getAddress() != null) order.setAddress(dto.getAddress());
        }

        if (user != null) {
            order.setUserName(user.getName());
        } else if (dto.getUserName() != null) {
            order.setUserName(dto.getUserName());
        }

        BigDecimal totalAmount = BigDecimal.ZERO;

        if (dto.getItems() != null && !dto.getItems().isEmpty()) {
            for (UserOrderSubmitDTO.OrderItemDTO item : dto.getItems()) {
                BigDecimal itemAmount = item.getAmount().multiply(new BigDecimal(item.getNumber()));
                totalAmount = totalAmount.add(itemAmount);
            }
        }

        // 添加配送费
        BigDecimal deliveryFee = new BigDecimal("5.00");
        totalAmount = totalAmount.add(deliveryFee);

        BigDecimal discountAmount = BigDecimal.ZERO;
        if (dto.getUserCouponId() != null) {
            UserCoupon userCoupon = userCouponMapper.selectById(dto.getUserCouponId());
            if (userCoupon == null || !userCoupon.getUserId().equals(userId)) {
                throw new BusinessException("优惠券不存在或不属于当前用户");
            }
            if (userCoupon.getStatus() != null && userCoupon.getStatus() != 0) {
                throw new BusinessException("优惠券已使用或已过期");
            }
            Coupon coupon = couponMapper.selectById(userCoupon.getCouponId());
            if (coupon == null) {
                throw new BusinessException("优惠券信息不存在");
            }
            if (coupon.getMinAmount() != null && totalAmount.compareTo(coupon.getMinAmount()) < 0) {
                throw new BusinessException("订单金额未达到优惠券使用门槛");
            }
            discountAmount = coupon.getDiscount() != null ? coupon.getDiscount() : BigDecimal.ZERO;
            if (discountAmount.compareTo(totalAmount) > 0) {
                discountAmount = totalAmount;
            }
            // 折扣券：按比例计算优惠金额
            if (coupon.getType() != null && coupon.getType() == 1) {
                BigDecimal rate = discountAmount.divide(new BigDecimal("10"), 2, java.math.RoundingMode.HALF_UP);
                discountAmount = totalAmount.multiply(BigDecimal.ONE.subtract(rate));
            }
            userCoupon.setStatus(1);
            userCoupon.setOrderId(null);
            userCoupon.setUseTime(LocalDateTime.now());
            userCouponMapper.updateById(userCoupon);
        }

        order.setAmount(totalAmount.subtract(discountAmount));
        // 更新抵扣优惠金额到折扣前（前端已计算好总金额，确保数据库正确）
        if (dto.getAmount() != null) {
            order.setAmount(dto.getAmount());
        }
        // 记录金额明细
        order.setDishesAmount(totalAmount.subtract(deliveryFee));
        order.setDeliveryFee(deliveryFee);
        order.setDiscountAmount(discountAmount);
        if (dto.getUserCouponId() != null) {
            order.setUserCouponId(dto.getUserCouponId());
        }
        orderMapper.insert(order);

        if (dto.getItems() != null) {
            for (UserOrderSubmitDTO.OrderItemDTO item : dto.getItems()) {
                OrderDetail detail = new OrderDetail();
                detail.setOrderId(order.getId());
                detail.setDishId(item.getDishId());
                detail.setSetmealId(item.getSetmealId());
                detail.setDishFlavor(item.getDishFlavor());
                detail.setNumber(item.getNumber());
                detail.setAmount(item.getAmount());

                if (item.getName() != null && !item.getName().isEmpty()) {
                    detail.setName(item.getName());
                } else if (item.getDishId() != null) {
                    Dish dish = dishMapper.selectById(item.getDishId());
                    if (dish != null) {
                        detail.setName(dish.getName());
                        detail.setImage(dish.getImage());
                    }
                } else if (item.getSetmealId() != null) {
                    Setmeal setmeal = setmealMapper.selectById(item.getSetmealId());
                    if (setmeal != null) {
                        detail.setName(setmeal.getName());
                        detail.setImage(setmeal.getImage());
                    }
                }

                if (item.getImage() != null && !item.getImage().isEmpty()) {
                    detail.setImage(item.getImage());
                } else if (detail.getImage() == null || detail.getImage().isEmpty()) {
                    if (item.getDishId() != null) {
                        Dish dish = dishMapper.selectById(item.getDishId());
                        if (dish != null) detail.setImage(dish.getImage());
                    } else if (item.getSetmealId() != null) {
                        Setmeal setmeal = setmealMapper.selectById(item.getSetmealId());
                        if (setmeal != null) detail.setImage(setmeal.getImage());
                    }
                }

                orderDetailMapper.insert(detail);

                if (item.getDishId() != null) {
                    Dish dish = dishMapper.selectById(item.getDishId());
                    if (dish != null && dish.getStock() != null) {
                        int updated = dishMapper.deductStock(item.getDishId(), item.getNumber());
                        if (updated <= 0) {
                            throw new BusinessException("菜品「" + dish.getName() + "」库存不足");
                        }
                    }
                }
                if (item.getSetmealId() != null) {
                    Setmeal setmeal = setmealMapper.selectById(item.getSetmealId());
                    if (setmeal != null && setmeal.getStock() != null) {
                        int updated = setmealMapper.deductStock(item.getSetmealId(), item.getNumber());
                        if (updated <= 0) {
                            throw new BusinessException("套餐「" + setmeal.getName() + "」库存不足");
                        }
                    }
                }
            }
        }

        LambdaQueryWrapper<ShoppingCart> cartWrapper = new LambdaQueryWrapper<>();
        cartWrapper.eq(ShoppingCart::getUserId, userId);
        shoppingCartMapper.delete(cartWrapper);

        Map<String, Object> notification = new HashMap<>();
        notification.put("orderId", order.getId());
        notification.put("orderNumber", order.getNumber());
        notification.put("amount", order.getAmount());
        notification.put("userName", order.getUserName());
        notification.put("phone", DesensitizeUtil.phone(order.getPhone()));
        notification.put("address", order.getAddress());
        notification.put("orderTime", order.getOrderTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        notification.put("status", order.getStatus());
        orderWebSocketHandler.sendNewOrderNotification(notification);

        // 发送 RabbitMQ 消息（异步通知 + 延迟超时检测）
        OrderMessage orderMsg = OrderMessage.builder()
                .type("order.created")
                .orderId(order.getId())
                .orderNumber(order.getNumber())
                .userId(userId)
                .amount(order.getAmount())
                .status(order.getStatus())
                .timestamp(System.currentTimeMillis())
                .build();
        orderMessageProducer.sendOrderCreated(orderMsg);
        orderMessageProducer.sendOrderNotification(orderMsg);

        if (dto.getPayMethod() != null && dto.getPayMethod() == 2) {
            try {
                String paymentForm = paymentService.createPayment(order);
                order.setPaymentForm(paymentForm);
            } catch (Exception e) {
                log.error("创建支付宝支付失败: {}", e.getMessage());
            }
        }

        return order.getId();
    }

    @Override
    @Transactional
    public void cancelOrder(Long userId, Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException("订单不存在");
        }
        if (!OrderStatus.PENDING.getCode().equals(order.getStatus())) {
            throw new BusinessException("只能取消待接单的订单");
        }
        order.setStatus(OrderStatus.CANCELLED.getCode());
        order.setCancelReason("用户取消");
        orderMapper.updateById(order);

        restoreStock(orderId);

        orderWebSocketHandler.sendOrderCancelNotification(Map.of(
                "orderId", orderId,
                "orderNumber", order.getNumber() != null ? order.getNumber() : "",
                "reason", "用户取消"
        ));
    }

    @Override
    @Transactional
    public void applyRefund(Long userId, Long orderId, String reason, String images) {
        Order order = orderMapper.selectById(orderId);
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException("订单不存在");
        }
        Integer status = order.getStatus();
        // 仅不允许已取消和待付款的订单退款
        if (OrderStatus.CANCELLED.getCode().equals(status)) {
            throw new BusinessException("已取消的订单不可申请退款");
        }
        if (OrderStatus.PENDING.getCode().equals(status)) {
            throw new BusinessException("待付款订单请直接取消");
        }
        // 已完成订单：仅在送达后12小时内可申请退款
        if (OrderStatus.COMPLETED.getCode().equals(status)) {
            if (order.getActualDeliveryTime() == null) {
                // 如果没有送达时间，以下单时间+预计时间估算
                if (order.getOrderTime() != null && order.getOrderTime().plusHours(12).isBefore(LocalDateTime.now())) {
                    throw new BusinessException("订单已超过12小时，无法申请退款");
                }
            } else if (order.getActualDeliveryTime().plusHours(12).isBefore(LocalDateTime.now())) {
                throw new BusinessException("订单已送达超过12小时，无法申请退款");
            }
        }
        // 已有退款申请或已退款
        if (order.getRefundStatus() != null) {
            throw new BusinessException("该订单已有退款申请，请勿重复提交");
        }
        if (reason == null || reason.trim().isEmpty()) {
            throw new BusinessException("请填写退款原因");
        }
        order.setRefundStatus(0);
        order.setRefundReason(reason.trim());
        order.setRefundImages(images);
        order.setRefundCompletedTime(null);
        orderMapper.updateById(order);

        log.info("用户申请退款: orderId={}, reason={}", orderId, reason);

        orderWebSocketHandler.sendOrderStatusChange(userId, Map.of(
                "orderId", orderId,
                "status", status,
                "statusText", "用户已申请退款",
                "refundStatus", 0
        ));
    }

    @Override
    public Page<UserOrderVO> getRefundOrderList(Long userId, Integer page, Integer pageSize) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Order::getUserId, userId);
        wrapper.isNotNull(Order::getRefundStatus);
        wrapper.orderByDesc(Order::getOrderTime);

        Page<Order> orderPage = new Page<>(page, pageSize);
        orderPage = orderMapper.selectPage(orderPage, wrapper);

        List<Long> orderIds = orderPage.getRecords().stream()
                .map(Order::getId)
                .collect(Collectors.toList());

        Map<Long, List<OrderDetail>> detailMap = Map.of();
        if (!orderIds.isEmpty()) {
            LambdaQueryWrapper<OrderDetail> detailWrapper = new LambdaQueryWrapper<>();
            detailWrapper.in(OrderDetail::getOrderId, orderIds);
            List<OrderDetail> allDetails = orderDetailMapper.selectList(detailWrapper);
            detailMap = allDetails.stream()
                    .collect(Collectors.groupingBy(OrderDetail::getOrderId));
        }

        Map<Long, List<OrderDetail>> finalDetailMap = detailMap;
        Page<UserOrderVO> result = new Page<>(orderPage.getCurrent(), orderPage.getSize(), orderPage.getTotal());
        result.setRecords(orderPage.getRecords().stream()
                .map(order -> toVO(order, finalDetailMap.getOrDefault(order.getId(), List.of()), null))
                .collect(Collectors.toList()));
        return result;
    }

    private void restoreStock(Long orderId) {
        LambdaQueryWrapper<OrderDetail> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OrderDetail::getOrderId, orderId);
        List<OrderDetail> details = orderDetailMapper.selectList(wrapper);
        for (OrderDetail detail : details) {
            if (detail.getDishId() != null) {
                dishMapper.restoreStock(detail.getDishId(), detail.getNumber());
            }
            if (detail.getSetmealId() != null) {
                setmealMapper.restoreStock(detail.getSetmealId(), detail.getNumber());
            }
        }
    }

    @Override
    @Transactional
    public void repetitionOrder(Long userId, Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException("订单不存在");
        }

        LambdaQueryWrapper<OrderDetail> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OrderDetail::getOrderId, orderId);
        List<OrderDetail> details = orderDetailMapper.selectList(wrapper);

        for (OrderDetail detail : details) {
            ShoppingCart cart = new ShoppingCart();
            cart.setUserId(userId);
            cart.setDishId(detail.getDishId());
            cart.setSetmealId(detail.getSetmealId());
            cart.setDishFlavor(detail.getDishFlavor());
            cart.setNumber(detail.getNumber());
            cart.setAmount(detail.getAmount());
            cart.setName(detail.getName());
            cart.setImage(detail.getImage());
            cart.setCreateTime(LocalDateTime.now());
            shoppingCartMapper.insert(cart);
        }
    }

    private UserOrderVO toVO(Order order, List<OrderDetail> details, Review review) {
        UserOrderVO vo = new UserOrderVO();
        BeanUtils.copyProperties(order, vo);

        OrderStatus statusEnum = OrderStatus.fromCode(order.getStatus());
        vo.setStatusText(statusEnum != null ? statusEnum.getDesc() : "未知");

        vo.setDetails(details.stream().map(d -> {
            UserOrderDetailVO detailVO = new UserOrderDetailVO();
            BeanUtils.copyProperties(d, detailVO);
            detailVO.setImage(ossImageService.convertUrl(d.getImage()));
            return detailVO;
        }).collect(Collectors.toList()));

        if (review != null) {
            OrderReviewVO reviewVO = new OrderReviewVO();
            BeanUtils.copyProperties(review, reviewVO);
            vo.setReview(reviewVO);
        }

        return vo;
    }

    private String generateOrderNumber() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }
}