package com.sky.vo.employee;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 管理员重置员工密码请求 DTO
 * <p>
 * 超级管理员重置指定员工的密码时使用。
 * </p>
 */
@Data
public class ResetPasswordDTO {
    @NotNull(message = "员工ID不能为空")
    private Long id;

    @NotBlank(message = "新密码不能为空")
    private String newPassword;
}