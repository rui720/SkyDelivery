package com.sky.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

/**
 * 评价实体类
 * <p>
 * 用户对订单中的菜品或套餐进行评价，包含评分（1-5星）、文字内容、
 * 图片等。商家可进行回复（reply）。
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("review")
public class Review {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @NotNull(message = "订单ID不能为空")
    private Long orderId;

    @NotNull(message = "用户ID不能为空")
    private Long userId;

    private Long dishId;
    private Long setmealId;

    @NotNull(message = "评分不能为空")
    @Min(value = 1, message = "评分最低为1")
    @Max(value = 5, message = "评分最高为5")
    private Integer rating;

    @Size(max = 500, message = "评价内容长度不能超过500")
    private String content;

    @Size(max = 1000, message = "图片路径长度不能超过1000")
    private String images;

    @Size(max = 500, message = "回复内容长度不能超过500")
    private String reply;

    private LocalDateTime replyTime;
    private LocalDateTime createTime;
}