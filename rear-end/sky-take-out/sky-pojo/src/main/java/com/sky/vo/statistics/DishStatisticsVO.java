package com.sky.vo.statistics;

import lombok.Data;
import java.math.BigDecimal;

/**
 * 菜品销售统计 VO
 * <p>
 * 菜品的销售数据统计，包含销量和销售额，按分类分组。
 * </p>
 */
@Data
public class DishStatisticsVO {
    private String name;
    private String categoryName;
    private Integer salesCount;
    private BigDecimal totalAmount;
}
