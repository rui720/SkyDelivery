package com.sky.vo.category;

import lombok.Data;

/**
 * 分类简要响应 VO
 * <p>
 * C 端使用的精简分类信息，用于菜单展示。
 * </p>
 */
@Data
public class CategorySimpleVO {
    private Long id;
    private String name;
    private Integer type;
    private Integer sort;
    private Integer status;
}