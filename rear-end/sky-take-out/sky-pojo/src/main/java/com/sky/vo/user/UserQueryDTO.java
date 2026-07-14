package com.sky.vo.user;

import lombok.Data;

/**
 * 用户查询请求 DTO
 * <p>
 * 管理端用户列表查询参数，支持按姓名、手机号、性别筛选。
 * </p>
 */
@Data
public class UserQueryDTO {
    private String name;
    private String phone;
    private String sex;
    private Integer page = 1;
    private Integer size = 10;
}
