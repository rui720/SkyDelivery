package com.sky.vo.rider;

import lombok.Data;
import java.math.BigDecimal;

/**
 * 骑手端订单明细响应 VO
 * <p>
 * 骑手端查看订单中单个商品明细的简要信息。
 * </p>
 */
@Data
public class RiderOrderDetailVO {
    private Long id;
    private String name;
    private String image;
    private String dishFlavor;
    private Integer number;
    private BigDecimal amount;
}
