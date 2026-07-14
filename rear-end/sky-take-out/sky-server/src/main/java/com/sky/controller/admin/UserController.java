package com.sky.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sky.service.UserService;
import com.sky.tool.Result;
import com.sky.vo.user.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 管理端用户管理控制器
 * <p>
 * 提供管理端查看 C 端用户列表/详情功能。
 * </p>
 */
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
@Validated
@Tag(name = "用户管理", description = "管理端查看 C 端用户列表/详情")
public class UserController {

    private final UserService userService;

    @Operation(summary = "分页查询用户列表")
    @GetMapping("/page")
    public Result<Map<String, Object>> page(UserQueryDTO queryDTO) {
        Page<UserPageVO> page = userService.queryPage(queryDTO);
        Map<String, Object> result = new HashMap<>();
        result.put("total", page.getTotal());
        result.put("records", page.getRecords());
        result.put("current", page.getCurrent());
        result.put("size", page.getSize());
        return Result.success(result);
    }

    @Operation(summary = "查询用户详情")
    @GetMapping("/detail/{id}")
    public Result<UserDetailVO> detail(@PathVariable Long id) {
        return Result.success(userService.getDetailById(id));
    }
}