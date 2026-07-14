package com.sky.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 骑手收入实体类
 * <p>
 * 记录骑手的每笔收入明细，包括订单配送费、平台奖励等，
 * 按类型（type）区分收入来源。
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("rider_income")
public class RiderIncome {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @NotNull(message = "骑手ID不能为空")
    private Long riderId;

    @NotNull(message = "订单ID不能为空")
    private Long orderId;

    @NotNull(message = "金额不能为空")
    @Digits(integer = 8, fraction = 2, message = "金额格式不正确")
    private BigDecimal amount;

    private Integer type;
    private LocalDateTime createTime;
}