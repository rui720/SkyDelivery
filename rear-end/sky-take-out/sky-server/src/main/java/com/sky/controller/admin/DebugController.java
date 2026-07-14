package com.sky.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sky.entity.Employee;
import com.sky.service.EmployeeService;
import com.sky.tool.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 调试控制器（仅在开发环境生效）
 * <p>
 * 提供重置初始密码等开发调试接口，通过 {@code @Profile("dev")} 限制仅开发环境可用。
 * </p>
 */
@RestController
@RequestMapping("/api/debug")
@RequiredArgsConstructor
@Slf4j
@Profile("dev")
@Tag(name = "调试工具", description = "开发环境调试接口，仅 dev 环境可用")
public class DebugController {

    private final EmployeeService employeeService;
    private final PasswordEncoder passwordEncoder;

    @Operation(summary = "查询所有员工")
    @GetMapping("/employees")
    public Result<List<Employee>> getEmployees() {
        List<Employee> employees = employeeService.list();
        return Result.success(employees);
    }

    @Operation(summary = "测试密码加密")
    @GetMapping("/test-password")
    public Result<String> testPassword(@RequestParam String password) {
        String encrypted = passwordEncoder.encode(password);
        return Result.success("原始密码: " + password + ", BCrypt加密后: " + encrypted);
    }

    @Operation(summary = "检查 admin 账号状态")
    @GetMapping("/check-admin")
    public Result<String> checkAdmin() {
        LambdaQueryWrapper<Employee> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Employee::getUsername, "admin");
        Employee admin = employeeService.getOne(wrapper);
        
        if (admin == null) {
            return Result.error("admin用户不存在");
        }
        
        boolean matches = passwordEncoder.matches("123456", admin.getPassword());
        String info = "用户名: " + admin.getUsername() + 
                     ", 密码验证(123456): " + matches + 
                     ", 状态: " + admin.getStatus();
        return Result.success(info);
    }

    @Operation(summary = "测试登录")
    @PostMapping("/test-login")
    public Result<String> testLogin(@RequestBody LoginTestDTO dto) {
        LambdaQueryWrapper<Employee> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Employee::getUsername, dto.getUsername());
        Employee employee = employeeService.getOne(wrapper);

        if (employee == null) {
            return Result.error("账号不存在");
        }

        boolean passwordMatch = passwordEncoder.matches(dto.getPassword(), employee.getPassword());

        String result = "用户名: " + dto.getUsername() +
                       "\n密码匹配: " + passwordMatch;

        return Result.success(result);
    }

    public static class LoginTestDTO {
        private String username;
        private String password;
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }
}