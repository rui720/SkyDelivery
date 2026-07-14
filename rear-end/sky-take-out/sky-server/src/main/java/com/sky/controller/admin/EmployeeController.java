package com.sky.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sky.annotation.OperationLog;
import com.sky.annotation.RequireSuperAdmin;
import com.sky.service.EmployeeService;
import com.sky.tool.Result;
import com.sky.vo.employee.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.HashMap;
import java.util.Map;

/**
 * 管理端员工管理控制器
 * <p>
 * 提供员工增删改查、分页查询、密码重置、状态管理等功能。
 * 操作权限在 Service 层按角色分级校验：
 * <ul>
 *   <li>role=0 超级管理员：可管理所有员工</li>
 *   <li>role=1 普通管理员：仅可管理 role=2 普通员工</li>
 *   <li>role=2 普通员工：不可管理任何员工</li>
 * </ul>
 * </p>
 */
@RestController
@RequestMapping("/api/employee")
@RequiredArgsConstructor
@Validated
@Tag(name = "员工管理", description = "员工增删改查、分页查询、密码重置、状态管理")
public class EmployeeController {

    private final EmployeeService employeeService;

    /**
     * 分页查询员工列表
     */
    @Operation(summary = "分页查询员工列表")
    @GetMapping("/page")
    public Result<Map<String, Object>> page(EmployeeQueryDTO queryDTO) {
        Page<EmployeePageVO> page = employeeService.queryPage(queryDTO);
        Map<String, Object> result = new HashMap<>();
        result.put("total", page.getTotal());
        result.put("records", page.getRecords());
        result.put("current", page.getCurrent());
        result.put("size", page.getSize());
        return Result.success(result);
    }

    /**
     * 获取员工详情（编辑时调用）
     */
    @Operation(summary = "查询员工详情")
    @GetMapping("/detail/{id}")
    public Result<EmployeeDetailDTO> detail(@PathVariable Long id) {
        return Result.success(employeeService.getDetailById(id));
    }

    /**
     * 新增员工
     */
    @Operation(summary = "新增员工")
    @OperationLog("新增员工")
    @PostMapping
    public Result<String> add(@Valid @RequestBody EmployeeSaveDTO saveDTO) {
        employeeService.saveEmployee(saveDTO);
        return Result.success("新增成功");
    }

    /**
     * 编辑员工
     */
    @Operation(summary = "编辑员工")
    @OperationLog("编辑员工")
    @PutMapping
    public Result<String> update(@Valid @RequestBody EmployeeSaveDTO saveDTO) {
        employeeService.updateEmployee(saveDTO);
        return Result.success("编辑成功");
    }

    /**
     * 删除员工
     */
    @Operation(summary = "删除员工")
    @OperationLog("删除员工")
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        employeeService.deleteEmployee(id);
        return Result.success("删除成功");
    }

    /**
     * 重置密码（仅超管可操作）
     */
    @Operation(summary = "重置密码", description = "仅超级管理员可操作")
    @RequireSuperAdmin
    @OperationLog("重置密码")
    @PutMapping("/reset-password")
    public Result<String> resetPassword(@Valid @RequestBody ResetPasswordDTO resetDTO) {
        employeeService.resetPassword(resetDTO);
        return Result.success("密码重置成功");
    }

    /**
     * 切换状态（启用/禁用）
     */
    @Operation(summary = "切换员工状态", description = "启用/禁用员工账号")
    @OperationLog("切换员工状态")
    @PutMapping("/status/{id}")
    public Result<String> toggleStatus(@PathVariable Long id, @RequestParam Integer status) {
        employeeService.toggleStatus(id, status);
        return Result.success("状态更新成功");
    }
}