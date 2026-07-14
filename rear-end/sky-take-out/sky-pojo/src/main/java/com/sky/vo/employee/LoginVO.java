package com.sky.vo.employee;

import lombok.Data;

/**
 * 员工登录响应 VO
 * <p>
 * 登录成功后返回给前端的员工信息及 Token，包含员工 ID、用户名、姓名、
 * 手机号、角色等基础信息。
 * </p>
 */
@Data
public class LoginVO {
    private Long id;
    private String username;
    private String name;
    private String phone;
    private String sex;
    private String idNumber;
    private Integer role;
    private String token;
}
