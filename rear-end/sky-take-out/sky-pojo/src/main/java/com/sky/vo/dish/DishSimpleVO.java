package com.sky.vo.dish;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

/**
 * 菜品简要响应 VO
 * <p>
 * C 端用户查看菜单时使用的精简菜品信息，包含分类名称和口味。
 * </p>
 */
@Data
public class DishSimpleVO {
    private Long id;
    private String name;
    private BigDecimal price;
    private String image;
    private String description;
    private Long categoryId;
    private String categoryName;
    private Integer status;
    private List<String> flavors;
}