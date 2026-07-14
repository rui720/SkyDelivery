package com.sky.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 菜品口味实体类
 * <p>
 * 定义菜品的可选口味，如"辣度：微辣/中辣/特辣"，
 * 通过 DishFlavorRelation 与菜品建立多对多关联。
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("dish_flavor")
public class DishFlavor {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Size(max = 50, message = "口味名称长度不能超过50")
    private String name;

    @Size(max = 50, message = "口味值长度不能超过50")
    private String value;

    private Integer sort;
}