package com.sky.vo.review;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 评价响应 VO
 * <p>
 * 管理端查看评价详情时的完整信息，包含订单号、用户信息、
 * 菜品名称、评分内容及商家回复，附带订单商品快照。
 * </p>
 */
@Data
public class ReviewVO {
    private Long id;
    private Long orderId;
    private String orderNumber;
    private BigDecimal orderAmount;
    private Long userId;
    private String userName;
    private Long dishId;
    private Long setmealId;
    private String dishName;
    private Integer rating;
    private String content;
    private String images;
    private String reply;
    private LocalDateTime replyTime;
    private LocalDateTime createTime;
    private List<OrderDishItem> orderDishes;
}
