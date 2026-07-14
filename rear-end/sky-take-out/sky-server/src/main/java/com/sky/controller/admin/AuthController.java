package com.sky.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sky.util.JwtUtil;
import com.sky.entity.Employee;
import com.sky.service.EmployeeService;
import com.sky.tool.Result;
import com.sky.util.SmsUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.sky.vo.employee.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 管理端认证控制器
 * <p>
 * 提供员工登录、登出、获取/修改个人信息、修改密码等认证相关接口。
 * 登录时使用 JWT 生成 Token，支持登录频率限制和账号锁定。
 * </p>
 */
@RestController
@RequestMapping("/api/auth")
@Slf4j
@RequiredArgsConstructor
@Tag(name = "认证管理", description = "员工登录、登出、个人信息修改、密码修改")
public class AuthController {

    private final EmployeeService employeeService;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;
    private final StringRedisTemplate redisTemplate;//Redis数据库操作类
    private final SmsUtil smsUtil;//短信发送工具类

    @Value("${sky.auth.login-max-retries:5}")
    private int loginMaxRetries;

    @Value("${sky.auth.login-lock-duration:15}")
    private int loginLockDuration;

    @Operation(summary = "员工登录", description = "密码方式登录，支持登录频率限制和账号锁定机制")
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO loginDTO) {
        String username = loginDTO.getUsername();
        log.info("员工登录: username={}", username);

        String lockKey = "login:lock:" + username;//锁定状态的key，用key去redis中查询
        String retryKey = "login:retry:" + username;//登录失败次数的key，用key去redis中查询

        Boolean isLocked = redisTemplate.hasKey(lockKey);
        if (Boolean.TRUE.equals(isLocked)) {
            long ttl = redisTemplate.getExpire(lockKey, TimeUnit.SECONDS);//获取锁的剩余有效期
            log.warn("账号已被锁定: username={}, 剩余{}秒", username, ttl);
            return Result.error(429, "登录失败次数过多，账号已被锁定 " + ttl + " 秒，请稍后重试");
        }

        LambdaQueryWrapper<Employee> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Employee::getUsername, username);
        Employee employee = employeeService.getOne(wrapper);

        if (employee == null) {
            return Result.error(401, "账号不存在");
        }

        if (employee.getStatus() != null && employee.getStatus() == 0) {
            return Result.error(403, "账号已被禁用");
        }

        if (!passwordEncoder.matches(loginDTO.getPassword(), employee.getPassword())) {//验证密码
            String retryStr = redisTemplate.opsForValue().get(retryKey);
            int retryCount = retryStr == null ? 0 : Integer.parseInt(retryStr);
            retryCount++;
            redisTemplate.opsForValue().set(retryKey, String.valueOf(retryCount), 1, TimeUnit.HOURS);

            int remaining = loginMaxRetries - retryCount;
            if (retryCount >= loginMaxRetries) {
                redisTemplate.opsForValue().set(lockKey, "1", loginLockDuration, TimeUnit.MINUTES);
                redisTemplate.delete(retryKey);
                log.warn("登录失败次数过多，账号已锁定: username={}, 锁定{}分钟", username, loginLockDuration);
                return Result.error(429, "登录失败次数过多，账号已被锁定 " + loginLockDuration + " 分钟，请稍后重试");
            }

            log.warn("密码错误: username={}, 剩余尝试次数={}", username, remaining);
            return Result.error(401, "密码错误，还剩 " + remaining + " 次尝试机会");
        }

        redisTemplate.delete(retryKey);
        redisTemplate.delete(lockKey);

        String token = jwtUtil.generateToken(employee.getId(), employee.getUsername(), employee.getName(), employee.getRole());

        LoginVO loginVO = new LoginVO();
        loginVO.setId(employee.getId());
        loginVO.setUsername(employee.getUsername());
        loginVO.setName(employee.getName());
        loginVO.setRole(employee.getRole());
        loginVO.setToken(token);

        log.info("员工登录成功: id={}, name={}", employee.getId(), employee.getName());
        return Result.success(loginVO);
    }

    @Operation(summary = "员工登出", description = "将 Token 加入黑名单")
    @PostMapping("/logout")
    public Result<String> logout(@RequestHeader("Authorization") String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            log.info("员工退出登录，Token: {}", token.substring(0, Math.min(10, token.length())) + "...");
            jwtUtil.addToBlacklist(token);
            log.info("Token已加入黑名单");
        } else {
            log.info("员工退出登录（无有效Token）");
        }
        return Result.success("退出成功");
    }

    @Operation(summary = "获取登录员工信息", description = "Token 即将过期时自动刷新并返回新 Token")
    @GetMapping("/info")
    public Result<LoginVO> getInfo(@RequestHeader("Authorization") String authHeader) {
        String token = authHeader.replace("Bearer ", "");//将字符串"Bearer"替换成空字符串""
        if (!jwtUtil.validateToken(token)) {
            return Result.error(401, "Token无效或已过期");
        }

        Long userId = jwtUtil.getUserId(token);
        Employee employee = employeeService.getById(userId);
        if (employee == null) {
            return Result.error(401, "用户不存在");
        }

        LoginVO loginVO = new LoginVO();
        loginVO.setId(employee.getId());
        loginVO.setUsername(employee.getUsername());
        loginVO.setName(employee.getName());
        loginVO.setPhone(employee.getPhone());
        loginVO.setSex(employee.getSex());
        loginVO.setIdNumber(employee.getIdNumber());
        loginVO.setRole(employee.getRole());

        if (jwtUtil.isTokenExpiringSoon(token)) {
            String newToken = jwtUtil.generateToken(userId, employee.getUsername(), employee.getName(), employee.getRole());
            loginVO.setToken(newToken);
        }

        return Result.success(loginVO);
    }

    @Operation(summary = "修改员工个人信息")
    @PutMapping("/profile")
    public Result<LoginVO> updateProfile(
            @RequestHeader("Authorization") String authHeader,
            @Valid @RequestBody UpdateProfileDTO updateProfileDTO) {
        String token = authHeader.replace("Bearer ", "");
        if (!jwtUtil.validateToken(token)) {
            return Result.error(401, "Token无效或已过期");
        }

        Long userId = jwtUtil.getUserId(token);
        Employee employee = employeeService.getById(userId);
        if (employee == null) {
            return Result.error(401, "用户不存在");
        }

        employee.setName(updateProfileDTO.getName());
        employee.setPhone(updateProfileDTO.getPhone());
        employee.setSex(updateProfileDTO.getSex());
        employee.setIdNumber(updateProfileDTO.getIdNumber());
        employee.setUpdateTime(LocalDateTime.now());
        employeeService.updateById(employee);

        LoginVO loginVO = new LoginVO();
        loginVO.setId(employee.getId());
        loginVO.setUsername(employee.getUsername());
        loginVO.setName(employee.getName());
        loginVO.setPhone(employee.getPhone());
        loginVO.setSex(employee.getSex());
        loginVO.setIdNumber(employee.getIdNumber());

        return Result.success(loginVO);
    }

    @Operation(summary = "修改密码", description = "需提供旧密码验证，修改后原 Token 自动失效")
    @PutMapping("/password")
    public Result<String> changePassword(
            @RequestHeader("Authorization") String authHeader,
            @Valid @RequestBody ChangePasswordDTO changePasswordDTO) {
        String token = authHeader.replace("Bearer ", "");
        if (!jwtUtil.validateToken(token)) {
            return Result.error(401, "Token无效或已过期");
        }

        Long userId = jwtUtil.getUserId(token);
        Employee employee = employeeService.getById(userId);
        if (employee == null) {
            return Result.error(401, "用户不存在");
        }

        if (!passwordEncoder.matches(changePasswordDTO.getOldPassword(), employee.getPassword())) {
            return Result.error(400, "旧密码不正确");
        }

        employee.setPassword(passwordEncoder.encode(changePasswordDTO.getNewPassword()));
        employee.setUpdateTime(LocalDateTime.now());
        employeeService.updateById(employee);

        jwtUtil.addToBlacklist(token);

        return Result.success("密码修改成功，请重新登录");
    }

    @Operation(summary = "手机号验证码登录")
    @PostMapping("/phone/login")
    public Result<LoginVO> phoneLogin(@RequestBody Map<String, String> params) {
        String phone = params.get("phone");
        String code = params.get("code");

        if (phone == null || !phone.matches("^1[3-9]\\d{9}$")) {
            return Result.error("手机号格式错误");
        }
        if (code == null || code.isEmpty()) {
            return Result.error("验证码不能为空");
        }

        String cachedCode = redisTemplate.opsForValue().get("sms:code:" + phone);
        if (cachedCode == null || !cachedCode.equals(code)) {
            return Result.error("验证码错误或已过期");
        }
        redisTemplate.delete("sms:code:" + phone);

        LambdaQueryWrapper<Employee> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Employee::getPhone, phone);
        Employee employee = employeeService.getOne(wrapper);

        if (employee == null) {
            return Result.error("该手机号未注册管理端账号");
        }
        if (employee.getStatus() != null && employee.getStatus() == 0) {
            return Result.error(403, "账号已被禁用");
        }

        String token = jwtUtil.generateToken(employee.getId(), employee.getUsername(), employee.getName(), employee.getRole());

        LoginVO loginVO = new LoginVO();
        loginVO.setId(employee.getId());
        loginVO.setUsername(employee.getUsername());
        loginVO.setName(employee.getName());
        loginVO.setPhone(employee.getPhone());
        loginVO.setRole(employee.getRole());
        loginVO.setToken(token);

        log.info("员工手机号登录成功: id={}, name={}, phone={}", employee.getId(), employee.getName(), phone);
        return Result.success(loginVO);
    }

    @Operation(summary = "忘记密码重置", description = "通过手机验证码验证身份后重置密码")
    @PostMapping("/reset-password")
    public Result<String> resetPassword(@RequestBody Map<String, String> params) {
        String phone = params.get("phone");
        String code = params.get("code");
        String newPassword = params.get("newPassword");

        if (phone == null || !phone.matches("^1[3-9]\\d{9}$")) {
            return Result.error("手机号格式错误");
        }
        if (code == null || code.isEmpty()) {
            return Result.error("验证码不能为空");
        }
        if (newPassword == null || newPassword.length() < 6) {
            return Result.error("新密码长度不能少于6位");
        }

        String cachedCode = redisTemplate.opsForValue().get("sms:code:" + phone);
        if (cachedCode == null || !cachedCode.equals(code)) {
            return Result.error("验证码错误或已过期");
        }
        redisTemplate.delete("sms:code:" + phone);

        LambdaQueryWrapper<Employee> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Employee::getPhone, phone);
        Employee employee = employeeService.getOne(wrapper);

        if (employee == null) {
            return Result.error("该手机号未注册管理端账号");
        }

        employee.setPassword(passwordEncoder.encode(newPassword));
        employee.setUpdateTime(LocalDateTime.now());
        employeeService.updateById(employee);

        log.info("员工密码重置成功: id={}, phone={}", employee.getId(), phone);
        return Result.success("密码重置成功");
    }
}