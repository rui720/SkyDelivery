package com.sky.vo.user;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

/**
 * 用户端菜品响应 VO
 * <p>
 * C 端用户查看菜单时使用的菜品信息，包含分类名称、口味列表和收藏状态。
 * </p>
 */
@Data
public class UserDishVO {
    private Long id;
    private String name;
    private BigDecimal price;
    private String image;
    private String description;
    private Long categoryId;
    private String categoryName;
    private List<String> flavors;
    private Boolean isFavorite;
}
