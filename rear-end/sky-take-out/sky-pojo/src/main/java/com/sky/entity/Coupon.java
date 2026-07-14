package com.sky.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 优惠券实体类
 * <p>
 * 定义优惠券的发放规则和使用条件，包括折扣类型（满减/折扣）、
 * 最低消费门槛、发行总量、每人限领数量、有效期等。
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("coupon")
public class Coupon {
    @TableId(value = "id", type = IdType.AUTO)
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