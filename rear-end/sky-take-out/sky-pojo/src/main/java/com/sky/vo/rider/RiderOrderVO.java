package com.sky.vo.rider;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 骑手端订单响应 VO
 * <p>
 * 骑手端查看配送订单时使用的订单信息，包含配送状态、
 * 预计送达时间和实际送达时间等。
 * </p>
 */
@Data
public class RiderOrderVO {
    private Long id;
    private String number;
    private LocalDateTime orderTime;
    private BigDecimal amount;
    private String remark;
    private String phone;
    private String address;
    private String userName;
    private String consignee;
    private Integer status;
    private String statusText;
    private Integer deliveryStatus;
    private String deliveryStatusText;
    private LocalDateTime estimatedDeliveryTime;
    private LocalDateTime actualDeliveryTime;
    private LocalDateTime pickupTime;
    private Double userLongitude;
    private Double userLatitude;
    /** 退款取货相关 */
    private Integer refundPickupStatus;
    private Long refundPickupRiderId;
    private String refundReason;
    private List<RiderOrderDetailVO> details;
}
