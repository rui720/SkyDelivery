package com.sky.vo.rider;

import lombok.Data;

/**
 * 骑手微信登录请求 DTO
 * <p>
 * 接收骑手微信小程序登录时返回的临时 code，用于换取 openid。
 * </p>
 */
@Data
public class RiderLoginDTO {
    private String code;
}

@Data
class RiderLoginVO {
    private Long id;
    private String name;
    private String phone;
    private String token;
}
