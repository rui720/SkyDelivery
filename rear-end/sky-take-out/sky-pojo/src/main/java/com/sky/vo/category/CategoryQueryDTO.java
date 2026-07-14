package com.sky.vo.category;

import lombok.Data;

/**
 * 分类查询请求 DTO
 * <p>
 * 管理端分类列表查询参数，支持按名称、类型、状态筛选。
 * </p>
 */
@Data
public class CategoryQueryDTO {
    private String name;
    private Integer type;
    private Integer status;
    private Integer page = 1;
    private Integer size = 10;
}
