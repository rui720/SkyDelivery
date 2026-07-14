package com.sky.vo.employee;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 员工修改个人信息请求 DTO
 * <p>
 * 员工修改个人资料时使用的请求体，姓名必填。
 * </p>
 */
@Data
public class UpdateProfileDTO {
    @NotBlank(message = "姓名不能为空")
    private String name;
    private String phone;
    private String sex;
    private String idNumber;
}
