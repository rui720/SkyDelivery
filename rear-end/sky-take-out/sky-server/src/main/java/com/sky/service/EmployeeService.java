package com.sky.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sky.entity.Employee;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sky.vo.employee.*;


/**
 * <p>
 * 员工表 服务类
 * </p>
 *
 * @author yr
 * @since 2026-04-17
 */
public interface EmployeeService extends IService<Employee> {

    /**
     * 分页查询员工列表
     */
    Page<EmployeePageVO> queryPage(EmployeeQueryDTO queryDTO);

    /**
     * 根据ID查询详情
     */
    EmployeeDetailDTO getDetailById(Long id);

    /**
     * 新增员工
     */
    void saveEmployee(EmployeeSaveDTO saveDTO);

    /**
     * 编辑员工
     */
    void updateEmployee(EmployeeSaveDTO saveDTO);

    /**
     * 删除员工
     */
    void deleteEmployee(Long id);

    /**
     * 重置密码
     */
    void resetPassword(ResetPasswordDTO resetDTO);

    /**
     * 切换状态（启用/禁用）
     */
    void toggleStatus(Long id, Integer status);

    void saveOrUpdateByExcel(String username, String name, String phone, String sex, String roleText);
}
