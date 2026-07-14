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
 * 套餐-菜品关联实体类
 * <p>
 * 记录套餐中包含的菜品及其数量（copies），
 * 用于套餐详情展示和库存扣减。
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("setmeal_dish")
public class SetmealDish {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @NotNull(message = "套餐ID不能为空")
    private Long setmealId;

    @NotNull(message = "菜品ID不能为空")
    private Long dishId;

    @Size(max = 50, message = "菜品名长度不能超过50")
    private String name;

    @Digits(integer = 8, fraction = 2, message = "单价格式不正确")
    private BigDecimal price;

    private Integer copies;
}