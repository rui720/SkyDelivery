package com.sky.vo.employee;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 员工详情响应 DTO
 * <p>
 * 返回员工完整信息给前端，用于详情展示或编辑回显。
 * </p>
 */
@Data
public class EmployeeDetailDTO {
    private Long id;
    private String name;
    private String username;
    private String phone;
    private String sex;
    private String idNumber;
    private Integer status;
    private Integer role;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}