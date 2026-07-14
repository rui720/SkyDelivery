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
 * 菜品实体类
 * <p>
 * 表示一道菜品的完整信息，包括名称、所属分类、价格、图片、描述、库存等。
 * 通过 categoryId 与分类关联，status 控制上下架状态。
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("dish")
public class Dish {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @NotNull(message = "菜品名称不能为空")
    @Size(max = 50, message = "菜品名称长度不能超过50")
    private String name;

    @NotNull(message = "分类ID不能为空")
    private Long categoryId;

    @NotNull(message = "价格不能为空")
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
}