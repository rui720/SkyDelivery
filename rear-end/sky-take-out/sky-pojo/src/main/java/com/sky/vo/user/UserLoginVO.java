package com.sky.vo.user;

import lombok.Data;

/**
 * 用户登录响应 VO
 * <p>
 * C 端用户微信/手机号登录成功后返回的用户信息及 Token。
 * </p>
 */
@Data
public class UserLoginVO {
    private Long id;
    private String openid;
    private String token;
    private String name;
    private String phone;
}
