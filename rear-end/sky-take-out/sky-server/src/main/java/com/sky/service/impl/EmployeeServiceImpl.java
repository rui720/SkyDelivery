package com.sky.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sky.entity.Employee;
import com.sky.mapper.EmployeeMapper;
import com.sky.service.EmployeeService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sky.util.DesensitizeUtil;
import com.sky.vo.employee.*;
import com.sky.util.SecurityUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.sky.exception.BusinessException;

/**
 * 员工服务实现
 * <p>
 * 实现员工管理功能：登录认证、增删改查、分页查询、密码重置、状态管理。
 * 使用 {@link PasswordEncoder} 进行密码加密，{@link SecurityUtils} 获取当前登录用户信息。
 * </p>
 */
@Service
public class EmployeeServiceImpl extends ServiceImpl<EmployeeMapper, Employee> implements EmployeeService {

    @Autowired
    private EmployeeMapper employeeMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public Page<EmployeePageVO> queryPage(EmployeeQueryDTO queryDTO) {
        // 构建查询条件
        LambdaQueryWrapper<Employee> wrapper = new LambdaQueryWrapper<>();

        // 关键字搜索：姓名或用户名
        if (StrUtil.isNotBlank(queryDTO.getKeyword())) {
            wrapper.and(w -> w
                    .like(Employee::getName, queryDTO.getKeyword())
                    .or()
                    .like(Employee::getUsername, queryDTO.getKeyword())
            );
        }

        // 状态筛选
        if (queryDTO.getStatus() != null) {
            wrapper.eq(Employee::getStatus, queryDTO.getStatus());
        }

        // 权限过滤
        Integer currentRole = SecurityUtils.getCurrentRole();
        if (currentRole != null && currentRole == 1) {
            // 普通管理员（role=1）只能看到普通员工（role=2）
            wrapper.eq(Employee::getRole, 2);
        } else if (currentRole != null && currentRole == 0) {
            // 超级管理员（role=0）列表中不可见自身，只能通过个人中心修改
            wrapper.ne(Employee::getId, SecurityUtils.getCurrentUserId());
        }

        // 按创建时间倒序
        wrapper.orderByDesc(Employee::getCreateTime);

        // 分页查询
        Page<Employee> page = new Page<>(queryDTO.getPage(), queryDTO.getSize());
        page = this.page(page, wrapper);

        // 转换为 DTO，并对手机号脱敏
        Page<EmployeePageVO> dtoPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        dtoPage.setRecords(page.getRecords().stream().map(emp -> {
            EmployeePageVO dto = new EmployeePageVO();
            BeanUtils.copyProperties(emp, dto);
            dto.setPhone(DesensitizeUtil.phone(emp.getPhone()));
            return dto;
        }).toList());

        return dtoPage;
    }

    @Override
    public EmployeeDetailDTO getDetailById(Long id) {
        Employee employee = employeeMapper.selectDetailById(id);
        if (employee == null) {
            throw new BusinessException("员工不存在");
        }

        EmployeeDetailDTO dto = new EmployeeDetailDTO();
        BeanUtils.copyProperties(employee, dto);
        return dto;
    }

    @Override
    @Transactional
    public void saveEmployee(EmployeeSaveDTO saveDTO) {
        // 超管有且只有一个，禁止创建新超管
        if (saveDTO.getRole() != null && saveDTO.getRole() == 0) {
            throw new BusinessException(403, "无法创建超级管理员，超管账号唯一");
        }

        // 校验：当前用户是否有权创建指定角色的员工
        Integer targetRole = saveDTO.getRole() != null ? saveDTO.getRole() : 2;
        if (!SecurityUtils.canManage(targetRole)) {
            throw new BusinessException(403, "无权创建同级或更高级别的员工");
        }

        LambdaQueryWrapper<Employee> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Employee::getUsername, saveDTO.getUsername());
        if (this.count(wrapper) > 0) {
            throw new BusinessException("用户名已存在");
        }

        Employee employee = new Employee();
        BeanUtils.copyProperties(saveDTO, employee);

        // 密码加密
        if (StrUtil.isNotBlank(saveDTO.getPassword())) {
            employee.setPassword(passwordEncoder.encode(saveDTO.getPassword()));
        } else {
            employee.setPassword(passwordEncoder.encode("123456"));
        }

        // 设置默认状态为启用
        if (employee.getStatus() == null) {
            employee.setStatus(1);
        }

        employee.setCreateUser(SecurityUtils.getCurrentUserId());

        this.save(employee);
    }

    @Override
    @Transactional
    public void updateEmployee(EmployeeSaveDTO saveDTO) {
        if (saveDTO.getId() == null) {
            throw new BusinessException("员工ID不能为空");
        }

        Employee existing = this.getById(saveDTO.getId());
        if (existing == null) {
            throw new BusinessException("员工不存在");
        }

        // 校验：当前用户是否有权管理目标员工
        if (!SecurityUtils.canManage(existing.getRole())) {
            throw new BusinessException(403, "无权修改同级或更高级别的员工");
        }

        // 自己不能修改自己的角色
        if (existing.getId().equals(SecurityUtils.getCurrentUserId()) && saveDTO.getRole() != null && !saveDTO.getRole().equals(existing.getRole())) {
            throw new BusinessException("不能修改自己的角色");
        }

        // 超管唯一：禁止将任何人改为超管
        if (saveDTO.getRole() != null && saveDTO.getRole() == 0) {
            throw new BusinessException(403, "无法创建超级管理员，超管账号唯一");
        }

        // 普通管理员（role=1）不能将员工升级为管理员
        Integer currentRole = SecurityUtils.getCurrentRole();
        if (currentRole != null && currentRole == 1 && saveDTO.getRole() != null && saveDTO.getRole() == 1) {
            throw new BusinessException(403, "无权将员工升级为管理员");
        }

        if (existing.getRole() != null && existing.getRole() == 0) {
            if (saveDTO.getRole() != null && saveDTO.getRole() != 0) {
                throw new BusinessException("不能修改超级管理员的角色");
            }
            if (saveDTO.getStatus() != null && saveDTO.getStatus() == 0) {
                throw new BusinessException("不能禁用超级管理员");
            }
        }

        int count = employeeMapper.countByUsernameExcludeId(saveDTO.getUsername(), saveDTO.getId());
        if (count > 0) {
            throw new BusinessException("用户名已存在");
        }

        Employee employee = this.getById(saveDTO.getId());
        if (employee == null) {
            throw new BusinessException("员工不存在");
        }

        BeanUtils.copyProperties(saveDTO, employee, "password", "createTime", "createUser");

        if (StrUtil.isNotBlank(saveDTO.getPassword())) {
            employee.setPassword(passwordEncoder.encode(saveDTO.getPassword()));
        }

        employee.setUpdateUser(SecurityUtils.getCurrentUserId());

        this.updateById(employee);
    }

    @Override
    @Transactional
    public void deleteEmployee(Long id) {
        Employee employee = this.getById(id);
        if (employee == null) {
            throw new BusinessException("删除失败，员工不存在");
        }
        if (employee.getRole() != null && employee.getRole() == 0) {
            throw new BusinessException("不能删除超级管理员");
        }
        // 校验：当前用户是否有权管理目标员工
        if (!SecurityUtils.canManage(employee.getRole())) {
            throw new BusinessException(403, "无权删除同级或更高级别的员工");
        }
        if (!this.removeById(id)) {
            throw new BusinessException("删除失败");
        }
    }

    @Override
    @Transactional
    public void resetPassword(ResetPasswordDTO resetDTO) {
        Employee existing = this.getById(resetDTO.getId());
        if (existing == null) {
            throw new BusinessException("员工不存在");
        }
        // 校验：当前用户是否有权管理目标员工
        if (!SecurityUtils.canManage(existing.getRole())) {
            throw new BusinessException(403, "无权重置同级或更高级别员工的密码");
        }
        String encryptedPwd = passwordEncoder.encode(resetDTO.getNewPassword());
        Long updateUser = SecurityUtils.getCurrentUserId();
        int result = employeeMapper.resetPassword(resetDTO.getId(), encryptedPwd, updateUser);
        if (result <= 0) {
            throw new BusinessException("重置密码失败，员工不存在");
        }
    }

    @Override
    @Transactional
    public void toggleStatus(Long id, Integer status) {
        Employee existing = this.getById(id);
        if (existing == null) {
            throw new BusinessException("员工不存在");
        }
        if (existing.getRole() != null && existing.getRole() == 0 && status == 0) {
            throw new BusinessException("不能禁用超级管理员");
        }
        // 校验：当前用户是否有权管理目标员工
        if (!SecurityUtils.canManage(existing.getRole())) {
            throw new BusinessException(403, "无权修改同级或更高级别员工的状态");
        }
        Employee employee = new Employee();
        employee.setId(id);
        employee.setStatus(status);
        employee.setUpdateUser(SecurityUtils.getCurrentUserId());
        if (!this.updateById(employee)) {
            throw new BusinessException("状态切换失败");
        }
    }

    @Override
    public void saveOrUpdateByExcel(String username, String name, String phone, String sex, String roleText) {
        Employee existing = this.lambdaQuery().eq(Employee::getUsername, username).one();
        String defaultPwd = passwordEncoder.encode("123456");
        if (existing != null) {
            existing.setName(name);
            if (!phone.isEmpty()) existing.setPhone(phone);
            if (!sex.isEmpty()) existing.setSex(sex);
            if (!roleText.isEmpty()) {
                existing.setRole(roleText.contains("超级管理员") ? 0 : roleText.contains("管理员") ? 1 : 2);
            }
            this.updateById(existing);
        } else {
            Employee emp = new Employee();
            emp.setUsername(username);
            emp.setName(name);
            emp.setPhone(phone.isEmpty() ? null : phone);
            emp.setSex(sex.isEmpty() ? null : sex);
            emp.setPassword(defaultPwd);
            emp.setStatus(1);
            emp.setRole(roleText.contains("管理员") ? 1 : 2);
            this.save(emp);
        }
    }

}
