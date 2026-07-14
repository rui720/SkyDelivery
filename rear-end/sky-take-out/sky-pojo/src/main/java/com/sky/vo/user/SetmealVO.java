package com.sky.vo.user;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class SetmealVO {
    private Long id;
    private String name;
    private String image;
    private String description;
    private BigDecimal price;
    private Integer status;
    private Long categoryId;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Boolean isFavorite;
}