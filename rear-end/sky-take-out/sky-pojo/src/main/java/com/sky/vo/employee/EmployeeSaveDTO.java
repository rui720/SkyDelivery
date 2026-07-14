package com.sky.vo.employee;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * 员工新增/编辑请求 DTO
 * <p>
 * 新增员工时密码必填，编辑员工时密码可不填。
 * 包含姓名、用户名、手机号等字段的校验。
 * </p>
 */
@Data
public class EmployeeSaveDTO {
    private Long id;

    @NotBlank(message = "姓名不能为空")
    private String name;

    @NotBlank(message = "用户名不能为空")
    private String username;

    // 新增时密码必填，编辑时可不填
    private String password;

    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    private String sex;

    private String idNumber;

    private Integer status;
    private Integer role;
}