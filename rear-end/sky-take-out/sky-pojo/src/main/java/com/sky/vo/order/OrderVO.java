package com.sky.vo.order;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 管理端订单响应 VO
 * <p>
 * 管理端查看订单列表/详情时使用的完整订单信息，
 * 包含用户信息、地址、金额、状态及订单明细。
 * </p>
 */
@Data
public class OrderVO {
    private Long id;
    private String orderNo;
    private LocalDateTime orderTime;
    private String userName;
    private String userPhone;
    private String address;
    private String addressRemark;
    private String remark;
    private BigDecimal totalAmount;
    private Integer status;
    private Boolean isUrgent;
    private Boolean showDetails;
    private String payMethod;
    private Integer refundStatus;
    private String refundReason;
    private String refundImages;
    private Integer refundType;
    private Integer refundPickupStatus;
    private Long refundPickupRiderId;
    private LocalDateTime refundCompletedTime;
    private String refundReply;
    private BigDecimal dishesAmount;
    private BigDecimal deliveryFee;
    private BigDecimal discountAmount;
    private List<OrderDetailVO> details;
}