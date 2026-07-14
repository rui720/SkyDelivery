package com.sky.vo.dish;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 菜品分页响应 VO
 * <p>
 * 管理端菜品列表分页查询的返回结果，包含分类名称和口味信息。
 * </p>
 */
@Data
public class DishPageVO {
    private Long id;
    private String name;
    private String categoryName;
    private Long categoryId;
    private BigDecimal price;
    private String image;
    private String description;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private List<String> flavors;

    public String getStatusText() {
        return status == 1 ? "起售" : "停售";
    }
}
