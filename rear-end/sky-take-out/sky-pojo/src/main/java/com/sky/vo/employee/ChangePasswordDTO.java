package com.sky.vo.employee;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 员工修改密码请求 DTO
 * <p>
 * 包含旧密码和新密码，用于员工自助修改登录密码。
 * </p>
 */
@Data
public class ChangePasswordDTO {
    @NotBlank(message = "旧密码不能为空")
    private String oldPassword;
    @NotBlank(message = "新密码不能为空")
    private String newPassword;
}
