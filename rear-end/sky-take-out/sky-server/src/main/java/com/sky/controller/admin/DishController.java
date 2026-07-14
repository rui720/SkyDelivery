package com.sky.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sky.annotation.OperationLog;
import com.sky.annotation.RequireSuperAdmin;
import com.sky.tool.Result;
import com.sky.service.DishService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.sky.vo.dish.*;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 管理端菜品管理控制器
 * <p>
 * 提供菜品的增删改查、分页查询、上下架管理、菜品搜索等功能。
 * 支持 Redis 缓存菜品数据。
 * </p>
 */
@RestController
@RequestMapping("/api/dish")
@RequiredArgsConstructor
@Validated
@Tag(name = "菜品管理", description = "菜品增删改查、上下架、分页查询、Redis 缓存")
public class DishController {

    private final DishService dishService;

    @Operation(summary = "分页查询菜品列表")
    @GetMapping("/page")
    public Result<Map<String, Object>> page(DishQueryDTO queryDTO) {
        Page<DishPageVO> page = dishService.queryPage(queryDTO);
        Map<String, Object> result = new HashMap<>();
        result.put("total", page.getTotal());
        result.put("records", page.getRecords());
        result.put("current", page.getCurrent());
        result.put("size", page.getSize());
        return Result.success(result);
    }

    @Operation(summary = "查询菜品详情")
    @GetMapping("/detail/{id}")
    public Result<DishDetailVO> detail(@PathVariable Long id) {
        return Result.success(dishService.getDetailById(id));
    }

    @Operation(summary = "新增菜品")
    @RequireSuperAdmin
    @OperationLog("新增菜品")
    @PostMapping
    public Result<String> add(@Valid @RequestBody DishSaveDTO saveDTO) {
        dishService.saveDish(saveDTO);
        return Result.success("新增成功");
    }

    @Operation(summary = "编辑菜品")
    @RequireSuperAdmin
    @OperationLog("编辑菜品")
    @PutMapping
    public Result<String> update(@Valid @RequestBody DishSaveDTO saveDTO) {
        dishService.updateDish(saveDTO);
        return Result.success("编辑成功");
    }

    @Operation(summary = "删除菜品", description = "force=true 时强制删除已关联套餐的菜品")
    @RequireSuperAdmin
    @OperationLog("删除菜品")
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean force) {
        dishService.deleteDish(id, force);
        return Result.success("删除成功");
    }

    @Operation(summary = "切换菜品状态", description = "上架/下架菜品")
    @RequireSuperAdmin
    @OperationLog("切换菜品状态")
    @PutMapping("/status/{id}")
    public Result<String> toggleStatus(@PathVariable Long id, @RequestParam Integer status) {
        dishService.toggleStatus(id, status);
        return Result.success("状态更新成功");
    }

    @Operation(summary = "菜品搜索列表", description = "支持按名称和状态筛选")
    @GetMapping("/list")
    public Result<List<DishSimpleVO>> list(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Integer status) {
        return Result.success(dishService.searchDish(name, status, null));
    }
}