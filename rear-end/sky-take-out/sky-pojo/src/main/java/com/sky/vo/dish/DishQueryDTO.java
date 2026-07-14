package com.sky.vo.dish;

import lombok.Data;

/**
 * 菜品查询请求 DTO
 * <p>
 * 管理端菜品列表查询参数，支持按名称、分类、状态筛选。
 * </p>
 */
@Data
public class DishQueryDTO {
    private String name;
    private Long categoryId;
    private Integer status;
    private Integer page = 1;
    private Integer size = 10;
}
