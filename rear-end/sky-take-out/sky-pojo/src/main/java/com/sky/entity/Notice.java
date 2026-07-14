package com.sky.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

/**
 * 公告实体类
 * <p>
 * 系统公告信息，支持分类（type）和发布状态（status）控制，
 * 用于向用户或骑手推送通知内容。
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("notice")
public class Notice {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @NotNull(message = "公告标题不能为空")
    @Size(max = 100, message = "公告标题长度不能超过100")
    private String title;

    @NotNull(message = "公告内容不能为空")
    private String content;

    private Integer type;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}