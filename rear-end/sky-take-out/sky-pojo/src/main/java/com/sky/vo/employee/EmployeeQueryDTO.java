package com.sky.vo.employee;

import lombok.Data;

/**
 * 员工查询请求 DTO
 * <p>
 * 管理端员工列表查询参数，支持按姓名/用户名关键字和状态筛选。
 * </p>
 */
@Data
public class EmployeeQueryDTO {
    private String keyword;      // 姓名/用户名
    private Integer status;      // 状态
    private Integer page = 1;
    private Integer size = 10;
}