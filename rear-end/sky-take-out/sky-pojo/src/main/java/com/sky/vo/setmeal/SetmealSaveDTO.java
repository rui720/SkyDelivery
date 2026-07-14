package com.sky.vo.setmeal;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

/**
 * 套餐新增/编辑请求 DTO
 * <p>
 * 包含套餐基本信息及套餐内菜品列表（setmealDishes），编辑时通过 id 标识。
 * </p>
 */
@Data
public class SetmealSaveDTO {
    private Long id;
    
    @NotBlank(message = "套餐名称不能为空")
    private String name;
    
    @NotNull(message = "分类ID不能为空")
    private Long categoryId;
    
    @NotNull(message = "价格不能为空")
    private BigDecimal price;

    @NotBlank(message = "套餐图片不能为空")
    private String image;
    private String description;
    private Integer status;
    
    @NotEmpty(message = "套餐中至少需要一个菜品")
    private List<SetmealDishDTO> setmealDishes;
}
