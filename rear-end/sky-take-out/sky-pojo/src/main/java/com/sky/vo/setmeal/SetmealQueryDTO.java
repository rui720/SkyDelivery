package com.sky.vo.setmeal;

import lombok.Data;

/**
 * 套餐查询请求 DTO
 * <p>
 * 管理端套餐列表查询参数，支持按名称、分类、状态筛选。
 * </p>
 */
@Data
public class SetmealQueryDTO {
    private String name;
    private Long categoryId;
    private Integer status;
    private Integer page = 1;
    private Integer size = 10;
}
