package com.sky.vo.user;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 用户分页响应 VO
 * <p>
 * 管理端用户列表分页查询的返回结果。
 * </p>
 */
@Data
public class UserPageVO {
    private Long id;
    private String openid;
    private String name;
    private String phone;
    private String sex;
    private String idNumber;
    private String avatar;
    private LocalDateTime createTime;
}
