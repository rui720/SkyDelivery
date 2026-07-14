package com.sky.controller.user;

import com.sky.util.UserContext;
import com.sky.service.RiderService;
import com.sky.service.UserOrderService;
import com.sky.tool.Result;
import com.sky.vo.user.UserOrderSubmitDTO;
import com.sky.vo.user.UserOrderVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 用户端订单控制器
 * <p>
 * 提供 C 端用户下单、取消订单、查看订单列表/详情、再来一单、申请退款等功能。
 * </p>
 */
@RestController
@RequestMapping("/api/user/order")
@RequiredArgsConstructor
@Tag(name = "C端-订单管理", description = "用户下单、取消订单、查看订单列表/详情、再来一单、申请退款")
public class UserOrderController {

    private final UserOrderService userOrderService;
    private final UserContext userContext;
    private final RiderService riderService;
    private final RedisTemplate<String, Object> redisTemplate;

    @Operation(summary = "分页查询订单列表", description = "按状态筛选用户订单")
    @GetMapping("/page")
    public Result<Page<UserOrderVO>> page(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Integer status) {
        Long userId = userContext.getCurrentUserId();
        return Result.success(userOrderService.getOrderList(userId, page, pageSize, status));
    }

    @Operation(summary = "查询退款订单列表", description = "获取当前用户所有有退款申请的订单")
    @GetMapping("/refund/list")
    public Result<Page<UserOrderVO>> refundList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        Long userId = userContext.getCurrentUserId();
        return Result.success(userOrderService.getRefundOrderList(userId, page, pageSize));
    }

    @Operation(summary = "查询订单详情")
    @GetMapping("/detail/{id}")
    public Result<UserOrderVO> detail(@PathVariable Long id) {
        Long userId = userContext.getCurrentUserId();
        return Result.success(userOrderService.getOrderDetail(userId, id));
    }

    @Operation(summary = "提交订单")
    @PostMapping("/submit")
    public Result<Map<String, Object>> submit(@RequestBody UserOrderSubmitDTO dto) {
        Long userId = userContext.getCurrentUserId();
        Long orderId = userOrderService.submitOrder(userId, dto);
        return Result.success("下单成功", Map.of("orderId", orderId));
    }

    @Operation(summary = "取消订单")
    @PutMapping("/cancel/{id}")
    public Result<String> cancel(@PathVariable Long id) {
        Long userId = userContext.getCurrentUserId();
        userOrderService.cancelOrder(userId, id);
        return Result.success("取消成功");
    }

    @Operation(summary = "再来一单")
    @PostMapping("/repetition/{id}")
    public Result<String> repetition(@PathVariable Long id) {
        Long userId = userContext.getCurrentUserId();
        userOrderService.repetitionOrder(userId, id);
        redisTemplate.delete("cart:" + userId);
        return Result.success("再来一单成功");
    }

    @Operation(summary = "申请退款", description = "提交退款申请，需填写原因和图片凭证")
    @PutMapping("/refund/{orderId}")
    public Result<String> refund(@PathVariable Long orderId, @RequestBody Map<String, String> params) {
        Long userId = userContext.getCurrentUserId();
        String reason = params.get("reason");
        String images = params.get("images");
        userOrderService.applyRefund(userId, orderId, reason, images);
        return Result.success("退款申请已提交，请等待审核");
    }

    @Operation(summary = "获取骑手位置")
    @GetMapping("/rider-location/{orderId}")
    public Result<Map<String, Object>> getRiderLocation(@PathVariable Long orderId) {
        userContext.getCurrentUserId();
        return Result.success(riderService.getRiderLocationByOrderId(orderId));
    }
}