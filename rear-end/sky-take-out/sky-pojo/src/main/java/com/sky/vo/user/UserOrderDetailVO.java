package com.sky.vo.user;

import lombok.Data;
import java.math.BigDecimal;

/**
 * 用户端订单明细响应 VO
 * <p>
 * C 端用户订单中单个商品明细的简要信息。
 * </p>
 */
@Data
public class UserOrderDetailVO {
    private Long id;
    private String name;
    private String image;
    private String dishFlavor;
    private Integer number;
    private BigDecimal amount;
}
