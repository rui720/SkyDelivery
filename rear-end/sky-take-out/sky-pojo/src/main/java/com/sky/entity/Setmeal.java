package com.sky.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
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
import java.util.List;

/**
 * 套餐实体类
 * <p>
 * 包含多个菜品的组合套餐，支持自定义套餐内菜品配置（setmealDishes 字段）。
 * 价格、库存等字段独立于单品管理。
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("setmeal")
public class Setmeal {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @NotNull(message = "套餐名称不能为空")
    @Size(max = 50, message = "套餐名称长度不能超过50")
    private String name;

    @NotNull(message = "分类ID不能为空")
    private Long categoryId;

    @NotNull(message = "套餐价格不能为空")
    @Digits(integer = 8, fraction = 2, message = "价格格式不正确")
    private BigDecimal price;

    @Size(max = 200, message = "图片路径长度不能超过200")
    private String image;

    @Size(max = 200, message = "描述长度不能超过200")
    private String description;

    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Long createUser;
    private Long updateUser;
    private Integer stock;

    @TableField(exist = false)
    private List<SetmealDish> setmealDishes;
}