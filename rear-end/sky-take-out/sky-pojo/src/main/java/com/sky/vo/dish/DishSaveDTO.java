package com.sky.vo.dish;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import java.math.BigDecimal;
import java.util.List;

/**
 * 菜品新增/编辑请求 DTO
 * <p>
 * 新增和编辑菜品时使用的请求体，包含菜品名称、分类、价格、
 * 图片、描述、口味列表等。编辑时通过 id 字段标识。
 * </p>
 */
@Data
public class DishSaveDTO {
    private Long id;

    @NotBlank(message = "菜品名称不能为空")
    private String name;

    @NotNull(message = "分类ID不能为空")
    private Long categoryId;

    @NotNull(message = "价格不能为空")
    @DecimalMin(value = "0.01", message = "价格必须大于0")
    private BigDecimal price;

    @NotBlank(message = "菜品图片不能为空")
    private String image;
    private String description;
    private Integer status = 1;
    private List<String> flavors;
}
