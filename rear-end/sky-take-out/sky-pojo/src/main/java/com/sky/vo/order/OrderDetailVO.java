package com.sky.vo.order;

import lombok.Data;

import java.math.BigDecimal;


/**
 * 订单明细响应 VO
 * <p>
 * 订单中单个菜品/套餐的明细信息，包含名称、口味、价格、数量、小计。
 * </p>
 */
@Data
public class OrderDetailVO {
    private Long id;
    private String name;
    private String flavor;
    private BigDecimal price;
    private Integer number;
    private BigDecimal amount;
}