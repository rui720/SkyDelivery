package com.sky.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sky.annotation.OperationLog;
import com.sky.annotation.RequireSuperAdmin;
import com.sky.tool.Result;
import com.sky.service.SetmealService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.sky.vo.setmeal.*;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.HashMap;
import java.util.Map;

/**
 * 管理端套餐管理控制器
 * <p>
 * 提供套餐的增删改查、分页查询、上下架管理等功能。
 * 支持 Redis 缓存套餐数据。
 * </p>
 */
@RestController
@RequestMapping("/api/setmeal")
@RequiredArgsConstructor
@Validated
@Tag(name = "套餐管理", description = "套餐增删改查、分页查询、上下架管理、Redis 缓存")
public class SetmealController {

    private final SetmealService setmealService;

    @Operation(summary = "分页查询套餐列表")
    @GetMapping("/page")
    public Result<Map<String, Object>> page(SetmealQueryDTO queryDTO) {
        Page<SetmealPageVO> page = setmealService.queryPage(queryDTO);
        Map<String, Object> result = new HashMap<>();
        result.put("total", page.getTotal());
        result.put("records", page.getRecords());
        result.put("current", page.getCurrent());
        result.put("size", page.getSize());
        return Result.success(result);
    }

    @Operation(summary = "查询套餐详情")
    @GetMapping("/detail/{id}")
    public Result<SetmealDetailVO> detail(@PathVariable Long id) {
        return Result.success(setmealService.getDetailById(id));
    }

    @Operation(summary = "新增套餐")
    @RequireSuperAdmin
    @OperationLog("新增套餐")
    @PostMapping
    public Result<String> add(@Valid @RequestBody SetmealSaveDTO saveDTO) {
        setmealService.saveSetmeal(saveDTO);
        return Result.success("新增成功");
    }

    @Operation(summary = "编辑套餐")
    @RequireSuperAdmin
    @OperationLog("编辑套餐")
    @PutMapping
    public Result<String> update(@Valid @RequestBody SetmealSaveDTO saveDTO) {
        setmealService.updateSetmeal(saveDTO);
        return Result.success("编辑成功");
    }

    @Operation(summary = "删除套餐")
    @RequireSuperAdmin
    @OperationLog("删除套餐")
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean force) {
        setmealService.deleteSetmeal(id, force);
        return Result.success("删除成功");
    }

    @Operation(summary = "切换套餐状态", description = "上架/下架套餐")
    @RequireSuperAdmin
    @OperationLog("切换套餐状态")
    @PutMapping("/status/{id}")
    public Result<String> toggleStatus(@PathVariable Long id, @RequestParam Integer status) {
        setmealService.toggleStatus(id, status);
        return Result.success("状态更新成功");
    }
}