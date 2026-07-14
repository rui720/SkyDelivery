package com.sky.controller.user;

import com.sky.util.UserContext;
import com.sky.service.CouponService;
import com.sky.tool.Result;
import com.sky.vo.coupon.CouponVO;
import com.sky.vo.coupon.UserCouponVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户端优惠券控制器
 * <p>
 * 提供 C 端用户查看可用优惠券、领取优惠券、查看已领取优惠券等功能。
 * </p>
 */
@Slf4j
@RestController
@RequestMapping("/api/user/coupon")
@RequiredArgsConstructor
@Tag(name = "C端-优惠券", description = "查看可用/已领取优惠券、领取优惠券")
public class UserCouponController {

    private final CouponService couponService;
    private final UserContext userContext;

    @Operation(summary = "查询可用优惠券")
    @GetMapping("/available")
    public Result<List<CouponVO>> available() {
        return Result.success(couponService.getCouponList());
    }

    @Operation(summary = "查询我的优惠券", description = "按状态筛选已领取的优惠券")
    @GetMapping("/my")
    public Result<List<UserCouponVO>> myCoupons(
            @RequestParam(required = false) Integer status) {
        Long userId = userContext.getCurrentUserId();
        return Result.success(couponService.getUserCoupons(userId, status));
    }

    @Operation(summary = "领取优惠券")
    @PostMapping("/receive/{couponId}")
    public Result<String> receive(@PathVariable Long couponId) {
        Long userId = userContext.getCurrentUserId();
        couponService.receiveCoupon(userId, couponId);
        return Result.success("领取成功");
    }

    @Operation(summary = "自动领取可用优惠券", description = "登录时调用，自动领取用户未领的可用券")
    @PostMapping("/auto-receive")
    public Result<List<String>> autoReceive() {
        Long userId = userContext.getCurrentUserId();
        log.info("用户自动领取优惠券: userId={}", userId);
        List<String> newCoupons = couponService.autoReceiveCoupons(userId);
        log.info("自动领取结果: userId={}, newCoupons={}", userId, newCoupons);
        return Result.success(newCoupons);
    }
}