package com.sky.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

/**
 * 配送异常实体类
 * <p>
 * 记录配送过程中发生的异常情况，如超时、洒漏、地址错误等，
 * 包含异常类型、描述、图片证据及处理结果。
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("delivery_exception")
public class DeliveryException {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @NotNull(message = "订单ID不能为空")
    private Long orderId;

    @NotNull(message = "骑手ID不能为空")
    private Long riderId;

    @NotNull(message = "异常类型不能为空")
    private Integer type;

    @Size(max = 500, message = "异常描述长度不能超过500")
    private String description;

    @Size(max = 1000, message = "图片路径长度不能超过1000")
    private String images;

    private Integer status;

    @Size(max = 500, message = "处理结果长度不能超过500")
    private String handleResult;

    private LocalDateTime createTime;
    private LocalDateTime handleTime;
}