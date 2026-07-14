package com.sky.vo.setmeal;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 套餐分页响应 VO
 * <p>
 * 管理端套餐列表分页查询的返回结果，包含分类名称。
 * </p>
 */
@Data
public class SetmealPageVO {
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
}
