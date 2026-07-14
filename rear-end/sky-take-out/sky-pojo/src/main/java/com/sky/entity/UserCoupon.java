package com.sky.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

/**
 * 用户-优惠券关联实体类
 * <p>
 * 记录用户领取和使用优惠券的情况，status 区分已领取/已使用/已过期，
 * 关联订单 ID 记录使用去向。
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("user_coupon")
public class UserCoupon {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long userId;
    private Long couponId;
    private Integer status;
    private Long orderId;
    private LocalDateTime useTime;
    private LocalDateTime createTime;
}