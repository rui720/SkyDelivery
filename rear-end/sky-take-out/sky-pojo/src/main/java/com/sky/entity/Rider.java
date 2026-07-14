package com.sky.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 骑手实体类
 * <p>
 * 骑手为正式员工，由管理员在管理端创建账号，使用用户名+密码登录。
 * </p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("rider")
public class Rider implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @NotNull(message = "用户名不能为空")
    @Size(max = 50, message = "用户名长度不能超过50")
    private String username;

    @NotNull(message = "密码不能为空")
    @Size(max = 100, message = "密码长度不能超过100")
    private String password;

    @Size(max = 50, message = "姓名长度不能超过50")
    private String name;

    @Size(max = 20, message = "手机号长度不能超过20")
    private String phone;

    @Size(max = 10, message = "性别长度不能超过10")
    private String sex;

    @Size(max = 20, message = "身份证号长度不能超过20")
    private String idNumber;

    @Size(max = 200, message = "头像路径长度不能超过200")
    private String avatar;

    private Integer status;
    private LocalDateTime createTime;
}