package com.sky.vo.user;

import lombok.Data;
import java.math.BigDecimal;

/**
 * 用户购物车响应 VO
 * <p>
 * C 端用户购物车中单个商品的信息，包含菜品/套餐名称、价格、口味、数量。
 * </p>
 */
@Data
public class UserCartVO {
    private Long id;
    private Long dishId;
    private Long setmealId;
    private String name;
    private String image;
    private BigDecimal amount;
    private String dishFlavor;
    private Integer number;
}
