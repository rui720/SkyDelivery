package com.sky.vo.user;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 订单评价响应 VO
 * <p>
 * C 端订单关联的评价信息，包含评分、内容、图片及商家回复。
 * </p>
 */
@Data
public class OrderReviewVO {
    private Long id;
    private Integer rating;
    private String content;
    private String images;
    private String reply;
    private LocalDateTime replyTime;
    private LocalDateTime createTime;
}
