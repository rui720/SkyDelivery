package com.sky.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 菜品-口味关联实体类
 * <p>
 * 建立菜品（Dish）与口味（DishFlavor）之间的多对多关联关系。
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("dish_flavor_relation")
public class DishFlavorRelation {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @NotNull(message = "菜品ID不能为空")
    private Long dishId;

    @NotNull(message = "口味ID不能为空")
    private Long flavorId;
}