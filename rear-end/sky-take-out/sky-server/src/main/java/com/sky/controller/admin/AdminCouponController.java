package com.sky.controller.admin;

import com.sky.annotation.OperationLog;
import com.sky.annotation.RequireSuperAdmin;
import com.sky.entity.Coupon;
import com.sky.service.CouponService;
import com.sky.tool.Result;
import com.sky.vo.coupon.CouponVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 管理端优惠券管理控制器
 * <p>
 * 提供优惠券的创建、编辑、删除、列表查询、状态变更等功能。
 * </p>
 */
@RestController
@RequestMapping("/api/admin/coupon")
@RequiredArgsConstructor
@Tag(name = "优惠券管理", description = "优惠券创建、编辑、删除、列表查询、状态变更")
public class AdminCouponController {

    private final CouponService couponService;

    @Operation(summary = "查询优惠券列表")
    @GetMapping("/list")
    public Result<List<CouponVO>> list() {
        return Result.success(couponService.getCouponList());
    }

    @Operation(summary = "创建优惠券")
    @RequireSuperAdmin
    @OperationLog("创建优惠券")
    @PostMapping
    public Result<String> create(@RequestBody Coupon coupon) {
        couponService.createCoupon(coupon);
        return Result.success("创建成功");
    }

    @Operation(summary = "更新优惠券状态", description = "启用/禁用优惠券")
    @RequireSuperAdmin
    @OperationLog("更新优惠券状态")
    @PutMapping("/status/{id}")
    public Result<String> updateStatus(@PathVariable Long id, @RequestBody Map<String, Integer> params) {
        couponService.updateCouponStatus(id, params.get("status"));
        return Result.success("状态更新成功");
    }

    @Operation(summary = "编辑优惠券")
    @RequireSuperAdmin
    @OperationLog("编辑优惠券")
    @PutMapping("/{id}")
    public Result<String> update(@PathVariable Long id, @RequestBody Coupon coupon) {
        coupon.setId(id);
        couponService.updateCoupon(coupon);
        return Result.success("编辑成功");
    }

    @Operation(summary = "删除优惠券")
    @RequireSuperAdmin
    @OperationLog("删除优惠券")
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        couponService.deleteCoupon(id);
        return Result.success("删除成功");
    }
}