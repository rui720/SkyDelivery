package com.sky.vo.notice;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 公告响应 VO
 * <p>
 * 系统公告的详细信息，包含标题、内容、类型和发布状态。
 * </p>
 */
@Data
public class NoticeVO {
    private Long id;
    private String title;
    private String content;
    private Integer type;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
