package com.sky.vo.employee;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 员工分页响应 VO
 * <p>
 * 员工列表分页查询的返回结果，手机号已脱敏展示，
 * 提供 getStatusText() 将状态码转为文字。
 * </p>
 */
@Data
public class EmployeePageVO {
    private Long id;
    private String name;
    private String username;
    private String phone;        // 已脱敏：138****0001
    private String sex;          // 男/女
    private Integer status;
    private Integer role;
    private LocalDateTime createTime;

    public String getStatusText() {
        return status == 1 ? "启用" : "禁用";
    }

    public String getRoleText() {
        return role != null && role == 0 ? "超级管理员" : "普通管理员";
    }
}