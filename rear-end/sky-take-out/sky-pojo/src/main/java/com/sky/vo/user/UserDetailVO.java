package com.sky.vo.user;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 用户详情响应 VO
 * <p>
 * 管理端查看用户详细信息时使用的数据结构。
 * </p>
 */
@Data
public class UserDetailVO {
    private Long id;
    private String openid;
    private String name;
    private String phone;
    private String sex;
    private String idNumber;
    private String avatar;
    private LocalDateTime createTime;
}
