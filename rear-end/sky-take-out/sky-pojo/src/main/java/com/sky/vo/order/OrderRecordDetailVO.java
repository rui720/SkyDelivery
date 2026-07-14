package com.sky.vo.order;

import lombok.Data;
import java.math.BigDecimal;

/**
 * 订单记录明细响应 VO
 * <p>
 * 订单记录中单个商品明细，包含菜品/套餐 ID，用于归档查询。
 * </p>
 */
@Data
public class OrderRecordDetailVO {
    private Long id;
    private String name;
    private String flavor;
    private BigDecimal price;
    private Integer number;
    private BigDecimal amount;
    private Long dishId;
    private Long setmealId;
}
