package com.sky.vo.order;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单记录响应 VO（操作记录）
 * <p>
 * 管理端订单操作记录/归档查询使用的完整订单信息，
 * 包含取消原因、拒单原因等管理相关字段。
 * </p>
 */
@Data
public class OrderRecordVO {
    private Long id;
    private String orderNo;
    private LocalDateTime orderTime;
    private LocalDateTime checkoutTime;
    private String userName;
    private String userPhone;
    private String address;
    private String remark;
    private BigDecimal totalAmount;
    private Integer status;
    private String payMethod;
    private String cancelReason;
    private String rejectionReason;
    private Integer refundStatus;
    private String refundReason;
    private String refundReply;
    private String refundImages;
    private Integer refundType;
    private Integer refundPickupStatus;
    private List<OrderRecordDetailVO> details;

    /** 金额明细 */
    private BigDecimal dishesAmount;
    private BigDecimal deliveryFee;
    private BigDecimal discountAmount;
    private Long userCouponId;
    private String couponName;
}
