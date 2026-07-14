package com.sky.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

/**
 * 员工实体类
 * <p>
 * 管理端员工账号信息，包含登录凭据、基本资料、角色权限等。
 * role 字段区分普通员工与超级管理员（0=超级管理员），status 控制账号是否可用。
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("employee")
public class Employee {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @NotNull(message = "姓名不能为空")
    @Size(max = 50, message = "姓名长度不能超过50")
    private String name;

    @NotNull(message = "用户名不能为空")
    @Size(max = 50, message = "用户名长度不能超过50")
    private String username;

    @NotNull(message = "密码不能为空")
    @Size(max = 100, message = "密码长度不能超过100")
    private String password;

    @Size(max = 20, message = "手机号长度不能超过20")
    private String phone;

    @Size(max = 10, message = "性别长度不能超过10")
    private String sex;

    @Size(max = 20, message = "身份证号长度不能超过20")
    private String idNumber;

    private Integer status;
    private Integer role;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Long createUser;
    private Long updateUser;
}