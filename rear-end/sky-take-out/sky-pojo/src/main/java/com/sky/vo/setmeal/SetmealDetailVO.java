package com.sky.vo.setmeal;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 套餐详情响应 VO
 * <p>
 * 套餐详情信息，包含分类名称及套餐内菜品列表，用于详情展示和编辑回显。
 * </p>
 */
@Data
public class SetmealDetailVO {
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
    private List<SetmealDishDTO> setmealDishes;
}
