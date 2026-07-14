package com.sky.vo.user;

import lombok.Data;

/**
 * 用户手机号登录请求 DTO
 * <p>
 * 接收手机号和验证码，用于手机号快捷登录。
 * </p>
 */
@Data
public class PhoneLoginDTO {
    private String phone;
    private String code;
}
