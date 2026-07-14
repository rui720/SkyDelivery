package com.sky.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sky.annotation.RequireSuperAdmin;
import com.sky.tool.Result;
import com.sky.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.sky.vo.category.*;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 管理端分类管理控制器
 * <p>
 * 提供菜品/套餐分类的增删改查、分页查询、状态管理等功能。
 * 支持 Redis 缓存。
 * </p>
 */
@RestController
@RequestMapping("/api/category")
@RequiredArgsConstructor
@Validated
@Tag(name = "分类管理", description = "菜品/套餐分类增删改查、分页查询、状态管理")
public class CategoryController {

    private final CategoryService categoryService;

    @Operation(summary = "分页查询分类列表")
    @GetMapping("/page")
    public Result<Map<String, Object>> page(CategoryQueryDTO queryDTO) {
        Page<CategoryPageVO> page = categoryService.queryPage(queryDTO);
        Map<String, Object> result = new HashMap<>();
        result.put("total", page.getTotal());
        result.put("records", page.getRecords());
        result.put("current", page.getCurrent());
        result.put("size", page.getSize());
        return Result.success(result);
    }

    @Operation(summary = "查询分类列表", description = "按类型和状态筛选")
    @GetMapping("/list")
    public Result<List<CategorySimpleVO>> list(
            @RequestParam(required = false) Integer type,
            @RequestParam(required = false) Integer status) {
        return Result.success(categoryService.getCategoryList(type, status));
    }

    @Operation(summary = "查询分类详情")
    @GetMapping("/detail/{id}")
    public Result<CategoryDetailVO> detail(@PathVariable Long id) {
        return Result.success(categoryService.getDetailById(id));
    }

    @Operation(summary = "新增分类")
    @RequireSuperAdmin
    @PostMapping
    public Result<String> add(@Valid @RequestBody CategorySaveDTO saveDTO) {
        categoryService.saveCategory(saveDTO);
        return Result.success("新增成功");
    }

    @Operation(summary = "编辑分类")
    @RequireSuperAdmin
    @PutMapping
    public Result<String> update(@Valid @RequestBody CategorySaveDTO saveDTO) {
        categoryService.updateCategory(saveDTO);
        return Result.success("编辑成功");
    }

    @Operation(summary = "删除分类")
    @RequireSuperAdmin
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        categoryService.deleteCategory(id);
        return Result.success("删除成功");
    }

    @Operation(summary = "切换分类状态", description = "启用/禁用分类")
    @RequireSuperAdmin
    @PutMapping("/status/{id}")
    public Result<String> toggleStatus(@PathVariable Long id, @RequestParam Integer status) {
        categoryService.toggleStatus(id, status);
        return Result.success("状态更新成功");
    }
}