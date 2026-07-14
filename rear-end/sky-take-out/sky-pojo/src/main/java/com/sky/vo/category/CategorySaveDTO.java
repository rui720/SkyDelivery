package com.sky.vo.category;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 分类新增/编辑请求 DTO
 * <p>
 * 新增和编辑分类时使用的请求体，包含分类名称、类型、排序等。
 * </p>
 */
@Data
public class CategorySaveDTO {
    private Long id;
    
    @NotBlank(message = "分类名称不能为空")
    private String name;
    
    @NotNull(message = "分类类型不能为空")
    private Integer type;
    
    private Integer sort;
    private Integer status;
}
