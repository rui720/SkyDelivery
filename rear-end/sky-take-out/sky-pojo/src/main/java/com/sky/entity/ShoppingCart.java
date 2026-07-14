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
import java.time.LocalDateTime;

/**
 * 购物车实体类
 * <p>
 * 记录用户在 C 端添加到购物车的商品信息，支持菜品和套餐两种类型，
 * 包含数量、口味、金额等，按用户维度隔离。
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("shopping_cart")
public class ShoppingCart {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @NotNull(message = "用户ID不能为空")
    private Long userId;

    private Long dishId;
    private Long setmealId;

    @Size(max = 100, message = "口味长度不能超过100")
    private String dishFlavor;

    private Integer number;

    @Digits(integer = 8, fraction = 2, message = "金额格式不正确")
    private BigDecimal amount;

    @Size(max = 200, message = "图片路径长度不能超过200")
    private String image;

    @Size(max = 50, message = "名称长度不能超过50")
    private String name;

    private LocalDateTime createTime;
}