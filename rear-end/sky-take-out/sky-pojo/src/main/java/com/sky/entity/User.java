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
 * 用户实体类
 * <p>
 * C 端消费者用户信息，支持微信小程序登录（openid）和手机号登录两种方式。
 * 存储用户基本资料如昵称、头像、手机号等。
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("`user`")
public class User {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @NotNull(message = "微信openid不能为空")
    @Size(max = 100, message = "openid长度不能超过100")
    private String openid;

    @Size(max = 50, message = "用户昵称长度不能超过50")
    private String name;

    @Size(max = 20, message = "手机号长度不能超过20")
    private String phone;

    @Size(max = 10, message = "性别长度不能超过10")
    private String sex;

    @Size(max = 20, message = "身份证号长度不能超过20")
    private String idNumber;

    @Size(max = 200, message = "头像路径长度不能超过200")
    private String avatar;

    private LocalDateTime createTime;
}