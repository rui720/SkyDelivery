package com.sky.vo.category;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 分类详情响应 VO
 * <p>
 * 分类的详细信息，用于详情展示或编辑回显。
 * </p>
 */
@Data
public class CategoryDetailVO {
    private Long id;
    private Integer type;
    private String name;
    private Integer sort;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
