package com.sky.vo.user;

import lombok.Data;

/**
 * 用户微信登录请求 DTO
 * <p>
 * 接收微信小程序登录时返回的临时 code，用于换取 openid。
 * </p>
 */
@Data
public class UserLoginDTO {
    private String code;
}
