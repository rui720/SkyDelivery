package com.sky.vo.category;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 分类分页响应 VO
 * <p>
 * 管理端分类列表分页查询的返回结果。
 * </p>
 */
@Data
public class CategoryPageVO {
    private Long id;
    private Integer type;
    private String name;
    private Integer sort;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
