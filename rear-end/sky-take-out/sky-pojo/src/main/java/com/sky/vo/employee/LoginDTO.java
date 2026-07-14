package com.sky.vo.employee;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 员工登录请求 DTO
 * <p>
 * 接收管理端登录的用户名和密码，包含字段校验。
 * </p>
 */
@Data
public class LoginDTO {

    @NotBlank(message = "用户名不能为空")
    private String username;

    @NotBlank(message = "密码不能为空")
    private String password;
}
