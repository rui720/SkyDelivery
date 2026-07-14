package com.sky.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.pagehelper.PageInfo;
import com.sky.constant.OrderStatus;
import com.sky.entity.Order;
import com.sky.entity.OrderDetail;
import com.sky.entity.Coupon;
import com.sky.entity.UserCoupon;
import com.sky.mapper.CouponMapper;
import com.sky.mapper.OrderDetailMapper;
import com.sky.mapper.UserCouponMapper;
import com.sky.mapper.OrderMapper;
import com.sky.service.OrderService;
import com.sky.util.DesensitizeUtil;
import com.sky.websocket.OrderWebSocketHandler;
import com.sky.vo.order.OrderDetailVO;
import com.sky.vo.order.OrderRecordVO;
import com.sky.vo.order.OrderStatusVO;
import com.sky.vo.order.OrderVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import com.sky.exception.BusinessException;

/**
 * 管理端订单服务实现
 * <p>
 * 实现管理端订单查询、状态流转（接单/拒单/备餐完成/配送/完成/取消）、
 * 订单状态统计及支付方式/订单状态文字转换。
 * 通过 {@link OrderWebSocketHandler} 推送订单状态变更通知。
 * </p>
 */
@Service
@Slf4j
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order> implements OrderService {
    @Autowired
    private OrderMapper ordersMapper;

    @Autowired
    private OrderDetailMapper orderDetailMapper;

    @Autowired
    private OrderWebSocketHandler webSocketHandler;

    @Autowired
    private CouponMapper couponMapper;

    @Autowired
    private UserCouponMapper userCouponMapper;

    @Override
    public PageInfo<OrderVO> getOrderListWithDetails(Integer page, Integer pageSize, String keyword, Integer status, LocalDate date, Boolean within24h, Integer refundStatus) {
        // 1. 先用 MyBatis-Plus 分页查询 orders 表（不含 LEFT JOIN order_detail）
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<Order>()
                .orderByDesc(Order::getOrderTime);

        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w ->
                    w.like(Order::getNumber, keyword)
                            .or().like(Order::getUserName, keyword)
                            .or().like(Order::getPhone, keyword)
            );
        }
        if (status != null) wrapper.eq(Order::getStatus, status);
        if (refundStatus != null) wrapper.eq(Order::getRefundStatus, refundStatus);
        if (date != null) wrapper.apply("DATE(order_time) = {0}", date);
        if (within24h != null && within24h) wrapper.apply("order_time >= DATE_SUB(NOW(), INTERVAL 24 HOUR)");

        Page<Order> orderPage = new Page<>(page, pageSize);
        orderPage = ordersMapper.selectPage(orderPage, wrapper);

        // 2. 批量加载 order_detail
        List<Long> orderIds = orderPage.getRecords().stream()
                .map(Order::getId)
                .collect(Collectors.toList());

        Map<Long, List<OrderDetail>> detailMap = Collections.emptyMap();
        if (!orderIds.isEmpty()) {
            LambdaQueryWrapper<OrderDetail> detailWrapper = new LambdaQueryWrapper<>();
            detailWrapper.in(OrderDetail::getOrderId, orderIds);
            List<OrderDetail> allDetails = orderDetailMapper.selectList(detailWrapper);
            detailMap = allDetails.stream()
                    .collect(Collectors.groupingBy(OrderDetail::getOrderId));
        }

        // 3. 组装 VO
        Map<Long, List<OrderDetail>> finalDetailMap = detailMap;
        List<OrderVO> voList = orderPage.getRecords().stream()
                .map(order -> toOrderVO(order, finalDetailMap.getOrDefault(order.getId(), Collections.emptyList())))
                .collect(Collectors.toList());

        // 4. 构造 PageInfo（兼容前端 PageInfo 结构）
        PageInfo<OrderVO> pageInfo = new PageInfo<>(voList);
        pageInfo.setTotal(orderPage.getTotal());
        pageInfo.setPageNum((int) orderPage.getCurrent());
        pageInfo.setPageSize((int) orderPage.getSize());
        pageInfo.setPages((int) orderPage.getPages());
        return pageInfo;
    }

    private OrderVO toOrderVO(Order order, List<OrderDetail> details) {
        OrderVO vo = new OrderVO();
        BeanUtils.copyProperties(order, vo);
        vo.setOrderNo(order.getNumber());
        vo.setTotalAmount(order.getAmount());
        vo.setUserPhone(DesensitizeUtil.phone(order.getPhone()));
        vo.setAddressRemark(order.getRemark());
        vo.setIsUrgent(false);
        vo.setShowDetails(false);
        vo.setDishesAmount(order.getDishesAmount());
        vo.setDeliveryFee(order.getDeliveryFee());
        vo.setDiscountAmount(order.getDiscountAmount());

        if (order.getPayMethod() != null) {
            vo.setPayMethod(order.getPayMethod() == 1 ? "微信支付" : "支付宝支付");
        }

        vo.setDetails(details.stream().map(d -> {
            OrderDetailVO detailVO = new OrderDetailVO();
            detailVO.setId(d.getId());
            detailVO.setName(d.getName());
            detailVO.setFlavor(d.getDishFlavor());
            detailVO.setPrice(d.getAmount());
            detailVO.setNumber(d.getNumber());
            detailVO.setAmount(d.getAmount().multiply(BigDecimal.valueOf(d.getNumber())));
            return detailVO;
        }).collect(Collectors.toList()));

        return vo;
    }

    @Override
    public OrderVO getOrderWithDetailsById(Long orderId) {
        OrderVO order = ordersMapper.selectOrderWithDetailsById(orderId);
        if (order != null) {
            order.setIsUrgent(false);
            order.setShowDetails(false);
            order.setUserPhone(DesensitizeUtil.phone(order.getUserPhone()));
        }
        return order;
    }

    @Override
    public String convertPayMethod(Integer payMethod) {
        if (payMethod == null) return "未知";
        switch (payMethod) {
            case 1: return "微信支付";
            case 2: return "支付宝支付";
            default: return "未知";
        }
    }

    @Override
    public String convertOrderStatus(Integer status) {
        if (status == null) return "未知";
        OrderStatus orderStatus = OrderStatus.fromCode(status);
        return orderStatus != null ? orderStatus.getDesc() : "未知";
    }

    @Override
    public OrderStatusVO getOrderStatusStatistics(Boolean within24h) {
        return ordersMapper.getOrderStatusStatistics(within24h);
    }

    @Override
    public void acceptOrder(Long orderId) {
        Order order = this.getById(orderId);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        if (!OrderStatus.PENDING.getCode().equals(order.getStatus())) {
            throw new BusinessException("订单状态不正确，无法接单");
        }
        order.setStatus(OrderStatus.COOKING.getCode());
        this.updateById(order);

        webSocketHandler.sendOrderStatusChange(order.getUserId(), java.util.Map.of(
                "orderId", orderId,
                "status", OrderStatus.COOKING.getCode(),
                "statusText", "商家已接单，正在备餐"
        ));
    }

    @Override
    public void rejectOrder(Long orderId, String reason) {
        Order order = this.getById(orderId);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        if (!OrderStatus.PENDING.getCode().equals(order.getStatus())) {
            throw new BusinessException("订单状态不正确，无法拒单");
        }
        order.setStatus(OrderStatus.CANCELLED.getCode());
        order.setRejectionReason(reason);
        this.updateById(order);

        webSocketHandler.sendOrderStatusChange(order.getUserId(), java.util.Map.of(
                "orderId", orderId,
                "status", OrderStatus.CANCELLED.getCode(),
                "statusText", "商家已拒单",
                "reason", reason != null ? reason : ""
        ));
    }

    @Override
    public void completeCooking(Long orderId) {
        Order order = this.getById(orderId);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        if (!OrderStatus.COOKING.getCode().equals(order.getStatus())) {
            throw new BusinessException("订单状态不正确，无法完成备餐");
        }
        order.setStatus(OrderStatus.PICKUP.getCode());
        this.updateById(order);

        webSocketHandler.sendOrderStatusChange(order.getUserId(), java.util.Map.of(
                "orderId", orderId,
                "status", OrderStatus.PICKUP.getCode(),
                "statusText", "备餐完成，等待骑手取餐"
        ));

        webSocketHandler.sendNewOrderToRider(java.util.Map.of(
                "orderId", orderId,
                "number", order.getNumber() != null ? order.getNumber() : "",
                "address", order.getAddress() != null ? order.getAddress() : "",
                "amount", order.getAmount() != null ? order.getAmount().toString() : "0"
        ));
    }

    @Override
    public void startDelivery(Long orderId) {
        Order order = this.getById(orderId);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        if (!OrderStatus.PICKUP.getCode().equals(order.getStatus())) {
            throw new BusinessException("订单状态不正确，无法开始配送");
        }
        order.setStatus(OrderStatus.DELIVERING.getCode());
        this.updateById(order);
    }

    @Override
    public void completeDelivery(Long orderId) {
        Order order = this.getById(orderId);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        if (!OrderStatus.DELIVERING.getCode().equals(order.getStatus())) {
            throw new BusinessException("订单状态不正确，无法完成配送");
        }
        order.setStatus(OrderStatus.COMPLETED.getCode());
        order.setCheckoutTime(LocalDateTime.now());
        this.updateById(order);
    }

    @Override
    public void approveRefund(Long orderId) {
        Order order = this.getById(orderId);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        if (order.getRefundStatus() == null || order.getRefundStatus() != 0) {
            throw new BusinessException("订单无待审核的退款申请");
        }
        order.setRefundStatus(1);
        order.setStatus(OrderStatus.CANCELLED.getCode());
        order.setRefundCompletedTime(LocalDateTime.now());
        this.updateById(order);

        // 如果有骑手取货，通知骑手取消
        if (order.getRefundPickupRiderId() != null) {
            webSocketHandler.sendOrderCancelNotification(Map.of(
                    "orderId", orderId,
                    "orderNumber", order.getNumber() != null ? order.getNumber() : "",
                    "reason", "退款已处理"
            ));
        }

        webSocketHandler.sendOrderStatusChange(order.getUserId(), Map.of(
                "orderId", orderId,
                "status", OrderStatus.CANCELLED.getCode(),
                "statusText", "退款已同意",
                "refundStatus", 1
        ));
    }

    @Override
    public void approveRefundWithPickup(Long orderId) {
        Order order = this.getById(orderId);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        if (order.getRefundStatus() == null || order.getRefundStatus() != 0) {
            throw new BusinessException("订单无待审核的退款申请");
        }

        // 设置取货退款类型
        order.setRefundType(1);
        order.setRefundPickupStatus(0); // 待骑手接单
        // 退款状态保持为0（待审核），待商家确认收货后再改为已退款
        this.updateById(order);

        log.info("商家发起退款取货: orderId={}, orderNumber={}", orderId, order.getNumber());

        // 通知骑手端有新的退款取货订单
        webSocketHandler.sendRefundPickupRequest(Map.of(
                "orderId", orderId,
                "number", order.getNumber() != null ? order.getNumber() : "",
                "address", order.getAddress() != null ? order.getAddress() : "",
                "phone", order.getPhone() != null ? order.getPhone() : "",
                "consignee", order.getConsignee() != null ? order.getConsignee() : "",
                "amount", order.getAmount() != null ? order.getAmount().toString() : "0"
        ));

        // 通知用户退款进度
        webSocketHandler.sendOrderStatusChange(order.getUserId(), Map.of(
                "orderId", orderId,
                "status", order.getStatus(),
                "statusText", "商家已安排骑手上门取货",
                "refundStatus", 0,
                "refundType", 1
        ));
    }

    @Override
    public void rejectRefund(Long orderId, String reason) {
        Order order = this.getById(orderId);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        if (order.getRefundStatus() == null || order.getRefundStatus() != 0) {
            throw new BusinessException("订单无待审核的退款申请");
        }
        order.setRefundStatus(2);
        order.setRejectionReason(reason);
        this.updateById(order);

        webSocketHandler.sendOrderStatusChange(order.getUserId(), Map.of(
                "orderId", orderId,
                "status", order.getStatus(),
                "statusText", "退款已拒绝",
                "refundStatus", 2,
                "reason", reason != null ? reason : ""
        ));
    }

    @Override
    public void replyRefund(Long orderId, String reply) {
        Order order = this.getById(orderId);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        if (order.getRefundStatus() == null) {
            throw new BusinessException("该订单没有退款申请");
        }
        order.setRefundReply(reply);
        this.updateById(order);

        log.info("商家回复退款申请: orderId={}, reply={}", orderId, reply);

        webSocketHandler.sendOrderStatusChange(order.getUserId(), Map.of(
                "orderId", orderId,
                "status", order.getStatus(),
                "statusText", "商家对退款申请进行了回复",
                "refundStatus", order.getRefundStatus(),
                "refundReply", reply
        ));
    }

    @Override
    public PageInfo<OrderRecordVO> getOrderRecordList(Integer page, Integer pageSize, String keyword, Integer status,
                                                       LocalDate startDate, LocalDate endDate,
                                                       BigDecimal minAmount, BigDecimal maxAmount, Integer dishType) {
        // 先用 MyBatis-Plus 分页查询 orders 表（不含 LEFT JOIN order_detail）
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<Order>()
                .orderByDesc(Order::getOrderTime);

        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w ->
                    w.like(Order::getNumber, keyword)
                            .or().like(Order::getUserName, keyword)
                            .or().like(Order::getPhone, keyword)
            );
        }
        if (status != null) wrapper.eq(Order::getStatus, status);
        if (startDate != null) wrapper.apply("DATE(order_time) >= {0}", startDate);
        if (endDate != null) wrapper.apply("DATE(order_time) <= {0}", endDate);
        if (minAmount != null) wrapper.ge(Order::getAmount, minAmount);
        if (maxAmount != null) wrapper.le(Order::getAmount, maxAmount);

        Page<Order> orderPage = new Page<>(page, pageSize);
        orderPage = ordersMapper.selectPage(orderPage, wrapper);

        // 批量加载 order_detail
        List<Long> orderIds = orderPage.getRecords().stream()
                .map(Order::getId)
                .collect(Collectors.toList());

        Map<Long, List<OrderDetail>> detailMap = Collections.emptyMap();
        if (!orderIds.isEmpty()) {
            LambdaQueryWrapper<OrderDetail> detailWrapper = new LambdaQueryWrapper<>();
            detailWrapper.in(OrderDetail::getOrderId, orderIds);
            List<OrderDetail> allDetails = orderDetailMapper.selectList(detailWrapper);
            // 如果有 dishType 过滤，在内存中过滤
            if (dishType != null) {
                if (dishType == 1) {
                    allDetails = allDetails.stream().filter(d -> d.getDishId() != null).collect(Collectors.toList());
                } else if (dishType == 2) {
                    allDetails = allDetails.stream().filter(d -> d.getSetmealId() != null).collect(Collectors.toList());
                }
            }
            detailMap = allDetails.stream()
                    .collect(Collectors.groupingBy(OrderDetail::getOrderId));
        }

        Map<Long, List<OrderDetail>> finalDetailMap = detailMap;
        List<OrderRecordVO> voList = orderPage.getRecords().stream()
                .map(order -> toOrderRecordVO(order, finalDetailMap.getOrDefault(order.getId(), Collections.emptyList())))
                .collect(Collectors.toList());

        PageInfo<OrderRecordVO> pageInfo = new PageInfo<>(voList);
        pageInfo.setTotal(orderPage.getTotal());
        pageInfo.setPageNum((int) orderPage.getCurrent());
        pageInfo.setPageSize((int) orderPage.getSize());
        pageInfo.setPages((int) orderPage.getPages());
        return pageInfo;
    }

    private OrderRecordVO toOrderRecordVO(Order order, List<OrderDetail> details) {
        OrderRecordVO vo = new OrderRecordVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getNumber());
        vo.setOrderTime(order.getOrderTime());
        vo.setCheckoutTime(order.getCheckoutTime());
        vo.setUserName(order.getUserName());
        vo.setUserPhone(order.getPhone());
        vo.setAddress(order.getAddress());
        vo.setRemark(order.getRemark());
        vo.setTotalAmount(order.getAmount());
        vo.setStatus(order.getStatus());
        vo.setPayMethod(order.getPayMethod() == 1 ? "微信支付" : order.getPayMethod() == 2 ? "支付宝支付" : "未知");
        vo.setCancelReason(order.getCancelReason());
        vo.setRejectionReason(order.getRejectionReason());
        vo.setRefundStatus(order.getRefundStatus());
        vo.setRefundReason(order.getRefundReason());
        vo.setRefundReply(order.getRefundReply());
        vo.setRefundImages(order.getRefundImages());
        vo.setRefundType(order.getRefundType());
        vo.setRefundPickupStatus(order.getRefundPickupStatus());
        vo.setDishesAmount(order.getDishesAmount());
        vo.setDeliveryFee(order.getDeliveryFee());
        vo.setDiscountAmount(order.getDiscountAmount());
        vo.setUserCouponId(order.getUserCouponId());

        // 获取优惠券名称
        if (order.getUserCouponId() != null) {
            UserCoupon uc = userCouponMapper.selectById(order.getUserCouponId());
            if (uc != null && uc.getCouponId() != null) {
                Coupon c = couponMapper.selectById(uc.getCouponId());
                if (c != null) {
                    vo.setCouponName(c.getName());
                }
            }
        }

        vo.setDetails(details.stream().map(d -> {
            com.sky.vo.order.OrderRecordDetailVO detailVO = new com.sky.vo.order.OrderRecordDetailVO();
            detailVO.setId(d.getId());
            detailVO.setName(d.getName());
            detailVO.setFlavor(d.getDishFlavor());
            detailVO.setPrice(d.getAmount());
            detailVO.setNumber(d.getNumber());
            detailVO.setAmount(d.getAmount().multiply(BigDecimal.valueOf(d.getNumber())));
            detailVO.setDishId(d.getDishId());
            detailVO.setSetmealId(d.getSetmealId());
            return detailVO;
        }).collect(Collectors.toList()));

        return vo;
    }
}