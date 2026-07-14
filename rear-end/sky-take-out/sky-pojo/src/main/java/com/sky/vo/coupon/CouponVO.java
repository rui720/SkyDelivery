package com.sky.vo.coupon;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 优惠券响应 VO
 * <p>
 * 管理端查看优惠券列表的完整信息，包含发行量、库存、有效期等。
 * </p>
 */
@Data
public class CouponVO {
    private Long id;
    private String name;
    private Integer type;
    private BigDecimal discount;
    private BigDecimal minAmount;
    private Integer totalCount;
    private Integer remainCount;
    private Integer perLimit;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer status;
    private LocalDateTime createTime;
}
