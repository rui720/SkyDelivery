package com.sky.vo.review;

import lombok.Data;
import java.math.BigDecimal;

/**
 * 订单菜品快照项
 * <p>
 * 评价中关联的订单商品简要信息，包含名称、数量、金额。
 * </p>
 */
@Data
public class OrderDishItem {
    private String name;
    private Integer number;
    private BigDecimal amount;
}
