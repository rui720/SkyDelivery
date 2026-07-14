package com.sky.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sky.annotation.OperationLog;
import com.sky.annotation.RequireSuperAdmin;
import com.sky.entity.DishFlavor;
import com.sky.entity.DishFlavorRelation;
import com.sky.mapper.DishFlavorMapper;
import com.sky.mapper.DishFlavorRelationMapper;
import com.sky.tool.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * 管理端口味管理控制器
 * <p>
 * 提供口味字典的增删改查、排序、批量操作。
 * 口味由管理员统一管理，菜品设置时从口味列表中选择。
 * </p>
 */
@RestController
@RequestMapping("/api/flavor")
@RequiredArgsConstructor
@Validated
@Tag(name = "口味管理", description = "口味字典增删改查、排序、批量操作")
public class FlavorController {

    private final DishFlavorMapper dishFlavorMapper;
    private final DishFlavorRelationMapper dishFlavorRelationMapper;

    /**
     * 获取所有口味列表（按 sort 升序、id 升序排列）
     */
    @Operation(summary = "查询所有口味列表")
    @GetMapping("/list")
    public Result<List<DishFlavor>> list() {
        LambdaQueryWrapper<DishFlavor> wrapper = new LambdaQueryWrapper<DishFlavor>()
                .orderByAsc(DishFlavor::getSort)
                .orderByAsc(DishFlavor::getId);
        List<DishFlavor> list = dishFlavorMapper.selectList(wrapper);
        return Result.success(list);
    }

    /**
     * 新增口味
     */
    @Operation(summary = "新增口味")
    @RequireSuperAdmin
    @OperationLog("新增口味")
    @PostMapping
    public Result<String> add(@Valid @RequestBody DishFlavor flavor) {
        // 检查是否已存在同名口味
        LambdaQueryWrapper<DishFlavor> wrapper = new LambdaQueryWrapper<DishFlavor>()
                .eq(DishFlavor::getName, flavor.getName());
        if (dishFlavorMapper.selectCount(wrapper) > 0) {
            return Result.error("口味名称已存在");
        }

        // 设置排序值：默认为当前最大 sort + 1
        if (flavor.getSort() == null) {
            LambdaQueryWrapper<DishFlavor> maxSortWrapper = new LambdaQueryWrapper<DishFlavor>()
                    .orderByDesc(DishFlavor::getSort)
                    .last("LIMIT 1");
            DishFlavor max = dishFlavorMapper.selectOne(maxSortWrapper);
            flavor.setSort(max != null ? max.getSort() + 1 : 0);
        }

        // value 默认与 name 相同
        if (flavor.getValue() == null || flavor.getValue().isEmpty()) {
            flavor.setValue(flavor.getName());
        }

        dishFlavorMapper.insert(flavor);
        return Result.success("新增成功");
    }

    /**
     * 修改口味名称
     */
    @Operation(summary = "修改口味")
    @RequireSuperAdmin
    @OperationLog("修改口味")
    @PutMapping
    public Result<String> update(@Valid @RequestBody DishFlavor flavor) {
        if (flavor.getId() == null) {
            return Result.error("口味ID不能为空");
        }

        // 检查是否存在
        DishFlavor existing = dishFlavorMapper.selectById(flavor.getId());
        if (existing == null) {
            return Result.error("口味不存在");
        }

        // 检查名称是否与其他口味重复
        LambdaQueryWrapper<DishFlavor> wrapper = new LambdaQueryWrapper<DishFlavor>()
                .eq(DishFlavor::getName, flavor.getName())
                .ne(DishFlavor::getId, flavor.getId());
        if (dishFlavorMapper.selectCount(wrapper) > 0) {
            return Result.error("口味名称已存在");
        }

        if (flavor.getName() != null) {
            existing.setName(flavor.getName());
            existing.setValue(flavor.getName());
        }
        if (flavor.getSort() != null) {
            existing.setSort(flavor.getSort());
        }

        dishFlavorMapper.updateById(existing);
        return Result.success("修改成功");
    }

    /**
     * 删除口味（同时删除关联关系）
     */
    @Operation(summary = "删除口味")
    @RequireSuperAdmin
    @OperationLog("删除口味")
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable @NotNull Long id) {
        DishFlavor existing = dishFlavorMapper.selectById(id);
        if (existing == null) {
            return Result.error("口味不存在");
        }

        // 先删除关联关系
        LambdaQueryWrapper<DishFlavorRelation> relationWrapper = new LambdaQueryWrapper<DishFlavorRelation>()
                .eq(DishFlavorRelation::getFlavorId, id);
        dishFlavorRelationMapper.delete(relationWrapper);

        dishFlavorMapper.deleteById(id);
        return Result.success("删除成功");
    }

    /**
     * 批量删除口味
     */
    @Operation(summary = "批量删除口味")
    @RequireSuperAdmin
    @OperationLog("批量删除口味")
    @DeleteMapping("/batch")
    public Result<String> batchDelete(@RequestBody List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的口味");
        }

        // 删除关联关系
        LambdaQueryWrapper<DishFlavorRelation> relationWrapper = new LambdaQueryWrapper<DishFlavorRelation>()
                .in(DishFlavorRelation::getFlavorId, ids);
        dishFlavorRelationMapper.delete(relationWrapper);

        dishFlavorMapper.deleteBatchIds(ids);
        return Result.success("批量删除成功");
    }

    /**
     * 批量更新排序
     */
    @Operation(summary = "批量更新口味排序")
    @RequireSuperAdmin
    @OperationLog("更新口味排序")
    @PutMapping("/batch/sort")
    public Result<String> batchSort(@RequestBody List<DishFlavor> flavors) {
        if (flavors == null || flavors.isEmpty()) {
            return Result.error("排序数据不能为空");
        }

        for (DishFlavor flavor : flavors) {
            if (flavor.getId() != null && flavor.getSort() != null) {
                DishFlavor existing = dishFlavorMapper.selectById(flavor.getId());
                if (existing != null) {
                    existing.setSort(flavor.getSort());
                    dishFlavorMapper.updateById(existing);
                }
            }
        }
        return Result.success("排序更新成功");
    }
}