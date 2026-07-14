package com.sky.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

/**
 * 用户收藏实体类
 * <p>
 * 记录用户收藏的菜品或套餐，便于用户在个人中心快速查看和下单。
 * dishId 与 setmealId 互斥。
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("user_favorite")
public class UserFavorite {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @NotNull(message = "用户ID不能为空")
    private Long userId;

    private Long dishId;
    private Long setmealId;
    private LocalDateTime createTime;
}