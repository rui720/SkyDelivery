package com.sky.vo.setmeal;

import lombok.Data;
import java.math.BigDecimal;

/**
 * 套餐内菜品 DTO
 * <p>
 * 描述套餐中包含的某个菜品及其数量，用于套餐配置。
 * </p>
 */
@Data
public class SetmealDishDTO {
    private Long id;
    private Long dishId;
    private String name;
    private BigDecimal price;
    private Integer copies;
}
