package com.sky.vo.rider;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 配送异常响应 VO
 * <p>
 * 配送异常记录的详细信息，包含异常类型文字描述、状态文字描述及处理结果。
 * </p>
 */
@Data
public class DeliveryExceptionVO {
    private Long id;
    private Long orderId;
    private String orderNumber;
    private Integer type;
    private String typeText;
    private String description;
    private String images;
    private Integer status;
    private String statusText;
    private String handleResult;
    private LocalDateTime createTime;
    private LocalDateTime handleTime;
}
