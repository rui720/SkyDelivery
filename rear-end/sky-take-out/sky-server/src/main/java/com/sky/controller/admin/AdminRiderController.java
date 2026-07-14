package com.sky.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sky.annotation.OperationLog;
import com.sky.entity.Rider;
import com.sky.service.RiderService;
import com.sky.tool.Result;
import com.sky.vo.rider.RiderInfoVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 管理端骑手管理控制器
 * <p>
 * 提供管理端查看、管理骑手信息的功能。
 * </p>
 */
@RestController
@RequestMapping("/api/admin/rider")
@RequiredArgsConstructor
@Tag(name = "骑手管理", description = "骑手信息查询、增删改查、状态管理")
public class AdminRiderController {

    private final RiderService riderService;

    @Operation(summary = "分页查询骑手列表", description = "支持关键词搜索和状态筛选")
    @GetMapping("/page")
    public Result<Map<String, Object>> page(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        Page<Rider> riderPage = new Page<>(page, pageSize);
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Rider> wrapper =
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Rider>()
                        .orderByDesc(Rider::getCreateTime);
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like(Rider::getName, keyword).or().like(Rider::getPhone, keyword));
        }
        if (status != null) wrapper.eq(Rider::getStatus, status);

        riderService.page(riderPage, wrapper);

        Map<String, Object> result = new HashMap<>();
        result.put("total", riderPage.getTotal());
        result.put("records", riderPage.getRecords());
        result.put("current", riderPage.getCurrent());
        result.put("size", riderPage.getSize());
        return Result.success(result);
    }

    @Operation(summary = "查询骑手详情")
    @GetMapping("/detail/{id}")
    public Result<RiderInfoVO> detail(@PathVariable Long id) {
        return Result.success(riderService.getRiderInfo(id));
    }

    @Operation(summary = "更新骑手状态")
    @OperationLog("更新骑手状态")
    @PutMapping("/status/{id}")
    public Result<String> updateStatus(@PathVariable Long id, @RequestBody Map<String, Integer> params) {
        Integer status = params.get("status");
        riderService.updateRiderStatus(id, status);
        return Result.success("状态更新成功");
    }

    @Operation(summary = "新增骑手")
    @OperationLog("新增骑手")
    @PostMapping
    public Result<String> create(@RequestBody Map<String, String> params) {
        String username = params.get("username");
        String name = params.get("name");
        String phone = params.get("phone");
        String password = params.get("password");
        String sex = params.get("sex");
        String idNumber = params.get("idNumber");

        if (username == null || username.isEmpty()) return Result.error("用户名不能为空");
        if (name == null || name.isEmpty()) return Result.error("姓名不能为空");
        if (phone == null || phone.isEmpty()) return Result.error("手机号不能为空");
        if (password == null || password.isEmpty()) return Result.error("密码不能为空");

        riderService.createRider(username, name, phone, password, sex, idNumber);
        return Result.success("新增成功");
    }

    @Operation(summary = "编辑骑手")
    @OperationLog("编辑骑手")
    @PutMapping("/{id}")
    public Result<String> update(@PathVariable Long id, @RequestBody Map<String, String> params) {
        String username = params.get("username");
        String name = params.get("name");
        String phone = params.get("phone");
        String password = params.get("password");
        String sex = params.get("sex");
        String idNumber = params.get("idNumber");

        riderService.updateRider(id, username, name, phone, password, sex, idNumber);
        return Result.success("修改成功");
    }

    @Operation(summary = "删除骑手")
    @OperationLog("删除骑手")
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        riderService.deleteRider(id);
        return Result.success("删除成功");
    }
}