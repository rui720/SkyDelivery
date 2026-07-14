package com.sky.vo.user;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户端订单响应 VO
 * <p>
 * C 端用户查看自己的订单列表/详情时使用的完整订单信息，
 * 包含状态文字描述、订单明细和评价信息。
 * </p>
 */
@Data
public class UserOrderVO {
    private Long id;
    private String number;
    private LocalDateTime orderTime;
    private LocalDateTime checkoutTime;
    private Integer payMethod;
    private Integer status;
    private String statusText;
    private BigDecimal amount;
    private String remark;
    private String phone;
    private String address;
    private String userName;
    private String consignee;
    private String cancelReason;
    private String rejectionReason;
    private Integer refundStatus;
    private String refundReason;
    private String refundImages;
    private Integer refundType;
    private Integer refundPickupStatus;
    private Long refundPickupRiderId;
    private LocalDateTime refundCompletedTime;
    private String refundReply;
    private LocalDateTime actualDeliveryTime;
    private List<UserOrderDetailVO> details;
    private OrderReviewVO review;
}
