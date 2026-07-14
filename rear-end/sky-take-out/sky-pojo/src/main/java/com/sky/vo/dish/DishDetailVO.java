package com.sky.vo.dish;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 菜品详情响应 VO
 * <p>
 * 菜品详情信息，包含分类名称和口味列表，用于详情展示和编辑回显。
 * </p>
 */
@Data
public class DishDetailVO {
    private Long id;
    private String name;
    private Long categoryId;
    private String categoryName;
    private BigDecimal price;
    private String image;
    private String description;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private List<String> flavors;
}
