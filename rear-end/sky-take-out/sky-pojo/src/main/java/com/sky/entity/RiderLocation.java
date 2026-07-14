package com.sky.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 骑手位置记录实体类
 * <p>
 * 记录骑手的实时地理位置信息（经纬度），用于配送路线追踪和距离计算。
 * </p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("rider_location")
public class RiderLocation implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @NotNull(message = "骑手ID不能为空")
    private Long riderId;

    @NotNull(message = "经度不能为空")
    @Digits(integer = 3, fraction = 7, message = "经度格式不正确")
    private BigDecimal longitude;

    @NotNull(message = "纬度不能为空")
    @Digits(integer = 3, fraction = 7, message = "纬度格式不正确")
    private BigDecimal latitude;

    private LocalDateTime updateTime;
}