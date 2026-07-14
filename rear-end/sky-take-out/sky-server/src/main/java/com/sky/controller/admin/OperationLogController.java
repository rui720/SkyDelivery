package com.sky.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sky.entity.OperationLog;
import com.sky.service.OperationLogService;
import com.sky.tool.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

/**
 * 操作日志控制器
 * <p>
 * 提供管理端操作日志的查询功能，支持按模块、类型、关键字和时间范围过滤。
 * </p>
 */
@RestController
@RequestMapping("/api/admin/logs")
@RequiredArgsConstructor
@Tag(name = "操作日志", description = "管理端操作日志查询、审计跟踪")
public class OperationLogController {

    private final OperationLogService operationLogService;

    @GetMapping("/page")
    @Operation(summary = "分页查询操作日志", description = "支持按模块、操作类型、关键字和时间范围过滤")
    public Result<Page<OperationLog>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime start,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime end) {
        Page<OperationLog> result = operationLogService.pageQuery(page, pageSize, module, type, keyword, start, end);
        return Result.success(result);
    }

    @GetMapping("/modules")
    @Operation(summary = "获取所有模块名称列表", description = "用于前端日志筛选下拉框")
    public Result<java.util.List<String>> getModules() {
        return Result.success(operationLogService.listModules());
    }
}