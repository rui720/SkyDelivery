package com.sky.vo.rider;

import lombok.Data;

/**
 * 骑手信息响应 VO
 * <p>
 * 骑手个人资料信息，包含姓名、手机号、性别、头像、在线状态等。
 * </p>
 */
@Data
public class RiderInfoVO {
    private Long id;
    private String username;
    private String name;
    private String phone;
    private String sex;
    private String avatar;
    private Integer status;
    private String statusText;
}
