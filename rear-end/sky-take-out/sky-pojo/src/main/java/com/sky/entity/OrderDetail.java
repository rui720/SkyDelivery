package com.sky.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;

/**
 * 订单明细实体类
 * <p>
 * 记录一笔订单中每个菜品/套餐的具体信息，包括数量、单价、口味选择等。
 * 通过 orderId 关联所属订单，dishId/setmealId 标识对应的商品。
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("order_detail")
public class OrderDetail {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @NotNull(message = "订单ID不能为空")
    private Long orderId;

    private Long dishId;
    private Long setmealId;

    @Size(max = 100, message = "口味长度不能超过100")
    private String dishFlavor;

    @NotNull(message = "数量不能为空")
    private Integer number;

    @NotNull(message = "金额不能为空")
    @Digits(integer = 8, fraction = 2, message = "金额格式不正确")
    private BigDecimal amount;

    @Size(max = 50, message = "商品名长度不能超过50")
    private String name;

    @Size(max = 200, message = "图片路径长度不能超过200")
    private String image;
}