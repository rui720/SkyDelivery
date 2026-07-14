package com.sky.vo.coupon;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 用户优惠券响应 VO
 * <p>
 * C 端用户查看已领取优惠券时使用的信息，包含优惠券详情和使用状态。
 * </p>
 */
@Data
public class UserCouponVO {
    private Long id;
    private Long couponId;
    private String couponName;
    private Integer type;
    private BigDecimal discount;
    private BigDecimal minAmount;
    private Integer status;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private LocalDateTime useTime;
    private LocalDateTime createTime;
}
