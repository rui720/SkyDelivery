package com.sky.controller.rider;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sky.entity.Rider;
import com.sky.exception.BusinessException;
import com.sky.service.RiderService;
import com.sky.tool.Result;
import com.sky.util.JwtUtil;
import com.sky.vo.rider.RiderInfoVO;
import com.sky.vo.rider.RiderOrderVO;
import com.sky.vo.rider.RiderStatVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 骑手端控制器
 * <p>
 * 提供骑手登录（用户名+密码）、信息管理、在线状态管理、配送订单处理、
 * 统计数据、收入查看及异常上报等功能。
 * 骑手为正式员工，由管理员在管理端创建账号。
 * </p>
 */
@Slf4j
@RestController
@RequestMapping("/api/rider")
@RequiredArgsConstructor
@Tag(name = "骑手端", description = "骑手登录、信息管理、配送订单处理、统计数据、收入查看及异常上报等")
public class RiderController {

    private final RiderService riderService;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;

    private Long getRiderId(HttpServletRequest request) {
        String token = (String) request.getAttribute("currentToken");
        if (token == null) {
            throw new BusinessException(401, "未登录");
        }
        String type = jwtUtil.getTokenType(token);
        if (!"rider".equals(type)) {
            throw new BusinessException(403, "无权访问骑手端接口");
        }
        Long riderId = jwtUtil.getUserId(token);
        if (riderId == null) {
            throw new BusinessException(401, "无效的Token");
        }
        return riderId;
    }

    @Operation(summary = "骑手登录", description = "通过用户名和密码登录，登录后自动将状态设为空闲")
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody Map<String, String> params) {
        String username = params.get("username");
        String password = params.get("password");

        log.info("骑手登录请求: username={}", username);

        if (username == null || username.isEmpty()) return Result.error("用户名不能为空");
        if (password == null || password.isEmpty()) return Result.error("密码不能为空");

        Rider rider = riderService.lambdaQuery().eq(Rider::getUsername, username).one();
        if (rider == null) {
            log.warn("骑手登录失败: 用户名不存在 username={}", username);
            return Result.error("账号不存在");
        }

        log.info("骑手查询结果: id={}, username={}, passwordHash={}", rider.getId(), rider.getUsername(), rider.getPassword() != null ? "已设置" : "为空");

        if (!passwordEncoder.matches(password, rider.getPassword())) {
            log.warn("骑手登录失败: 密码错误 username={}", username);
            return Result.error("密码错误");
        }

        log.info("骑手登录成功: id={}, username={}", rider.getId(), rider.getUsername());

        // 登录后状态改为空闲
        if (rider.getStatus() == null || rider.getStatus() == 0 || rider.getStatus() == 3) {
            rider.setStatus(1);
            riderService.updateById(rider);
        }

        String token = jwtUtil.generateRiderToken(rider.getId(), rider.getName(), rider.getPhone());

        Map<String, Object> data = new HashMap<>();
        data.put("id", rider.getId());
        data.put("username", rider.getUsername());
        data.put("name", rider.getName());
        data.put("phone", rider.getPhone());
        data.put("avatar", rider.getAvatar());
        data.put("token", token);
        return Result.success(data);
    }

    @Operation(summary = "骑手退出登录", description = "退出登录并将状态设为离线")
    @PostMapping("/logout")
    public Result<String> logout(HttpServletRequest request) {
        Long riderId = getRiderId(request);
        Rider rider = riderService.getById(riderId);
        if (rider != null) {
            rider.setStatus(0);
            riderService.updateById(rider);
            log.info("骑手退出登录: id={}, username={}", riderId, rider.getUsername());
        }
        return Result.success("已退出登录");
    }

    @Operation(summary = "获取骑手信息", description = "获取当前登录骑手的个人信息")
    @GetMapping("/info")
    public Result<RiderInfoVO> getInfo(HttpServletRequest request) {
        Long riderId = getRiderId(request);
        return Result.success(riderService.getRiderInfo(riderId));
    }

    @Operation(summary = "更新骑手状态", description = "更新骑手在线状态：1-空闲、2-配送中、3-异常")
    @PutMapping("/status")
    public Result<String> updateStatus(
            @RequestBody Map<String, Integer> params,
            HttpServletRequest request) {
        Long riderId = getRiderId(request);
        Integer status = params.get("status");
        riderService.updateRiderStatus(riderId, status);
        return Result.success("状态更新成功");
    }

    @Operation(summary = "获取骑手统计数据", description = "获取骑手的订单完成数、好评率等统计数据")
    @GetMapping("/stat")
    public Result<RiderStatVO> getStat(HttpServletRequest request) {
        Long riderId = getRiderId(request);
        return Result.success(riderService.getRiderStat(riderId));
    }

    @Operation(summary = "查询可接订单列表", description = "分页查询当前可抢的单（待分配状态的订单）")
    @GetMapping("/order/available")
    public Result<Page<RiderOrderVO>> getAvailableOrders(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            HttpServletRequest request) {
        getRiderId(request);
        return Result.success(riderService.getAvailableOrders(page, pageSize));
    }

    @Operation(summary = "查询我的配送订单", description = "按配送状态筛选骑手已接单的订单列表")
    @GetMapping("/order/my")
    public Result<Page<RiderOrderVO>> getMyOrders(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Integer deliveryStatus,
            HttpServletRequest request) {
        Long riderId = getRiderId(request);
        return Result.success(riderService.getMyOrders(riderId, page, pageSize, deliveryStatus));
    }

    @Operation(summary = "查询订单配送详情", description = "根据订单ID获取配送详情信息")
    @GetMapping("/order/detail/{id}")
    public Result<RiderOrderVO> getOrderDetail(@PathVariable Long id, HttpServletRequest request) {
        getRiderId(request);
        return Result.success(riderService.getOrderDetail(id));
    }

    @Operation(summary = "接单", description = "骑手接单，将该订单分配给当前骑手")
    @PutMapping("/order/accept/{id}")
    public Result<String> acceptOrder(
            @PathVariable Long id,
            HttpServletRequest request) {
        Long riderId = getRiderId(request);
        riderService.acceptOrder(riderId, id);
        return Result.success("接单成功");
    }

    @Operation(summary = "取餐", description = "骑手到达商家取餐，更新订单状态为配送中")
    @PutMapping("/order/pickup/{id}")
    public Result<String> pickupOrder(
            @PathVariable Long id,
            HttpServletRequest request) {
        Long riderId = getRiderId(request);
        riderService.pickupOrder(riderId, id);
        return Result.success("取餐成功");
    }

    @Operation(summary = "开始配送", description = "骑手开始配送订单")
    @PutMapping("/order/deliver/{id}")
    public Result<String> deliverOrder(
            @PathVariable Long id,
            HttpServletRequest request) {
        Long riderId = getRiderId(request);
        riderService.deliverOrder(riderId, id);
        return Result.success("开始配送");
    }

    @Operation(summary = "送达订单", description = "骑手确认订单已送达完成")
    @PutMapping("/order/complete/{id}")
    public Result<String> completeOrder(
            @PathVariable Long id,
            HttpServletRequest request) {
        Long riderId = getRiderId(request);
        riderService.completeOrder(riderId, id);
        return Result.success("送达成功");
    }

    @Operation(summary = "更新骑手位置", description = "上报骑手当前经纬度坐标，用于轨迹追踪")
    @PutMapping("/location")
    public Result<String> updateLocation(
            @RequestBody Map<String, Double> params,
            HttpServletRequest request) {
        Long riderId = getRiderId(request);
        Double lng = params.get("lng");
        Double lat = params.get("lat");
        if (lng == null || lat == null) {
            return Result.error("经纬度不能为空");
        }
        riderService.updateLocation(riderId, lng, lat);
        return Result.success("位置更新成功");
    }

    @Operation(summary = "获取用户配送地址位置", description = "根据订单ID获取用户的收货地址坐标")
    @GetMapping("/order/user-location/{orderId}")
    public Result<Map<String, Object>> getUserDeliveryLocation(
            @PathVariable Long orderId,
            HttpServletRequest request) {
        getRiderId(request);
        return Result.success(riderService.getUserDeliveryLocation(orderId));
    }

    @Operation(summary = "查询骑手收入", description = "获取骑手的收入统计信息")
    @GetMapping("/income")
    public Result<Map<String, Object>> getIncome(HttpServletRequest request) {
        Long riderId = getRiderId(request);
        return Result.success(riderService.getRiderIncome(riderId));
    }

    @Operation(summary = "异常上报", description = "骑手上报配送过程中的异常情况")
    @PostMapping("/exception")
    public Result<String> reportException(
            @RequestBody Map<String, Object> params,
            HttpServletRequest request) {
        Long riderId = getRiderId(request);
        Long orderId = Long.valueOf(params.get("orderId").toString());
        Integer type = Integer.valueOf(params.get("type").toString());
        String description = (String) params.getOrDefault("description", "");
        String images = (String) params.getOrDefault("images", "");
        riderService.reportException(riderId, orderId, type, description, images);
        return Result.success("异常上报成功");
    }

    // ==================== 退款取货 ====================

    @Operation(summary = "查询可接退款取货订单", description = "分页查询待骑手接单的退款取货订单")
    @GetMapping("/refund-pickup/available")
    public Result<Page<RiderOrderVO>> getRefundPickupOrders(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            HttpServletRequest request) {
        getRiderId(request);
        return Result.success(riderService.getRefundPickupOrders(page, pageSize));
    }

    @Operation(summary = "接退款取货单", description = "骑手接单，上门取货")
    @PutMapping("/refund-pickup/accept/{id}")
    public Result<String> acceptRefundPickup(
            @PathVariable Long id,
            HttpServletRequest request) {
        Long riderId = getRiderId(request);
        riderService.acceptRefundPickup(riderId, id);
        return Result.success("接单成功");
    }

    @Operation(summary = "确认取货", description = "骑手已从用户处取走退货商品")
    @PutMapping("/refund-pickup/pickup/{id}")
    public Result<String> pickupRefundOrder(
            @PathVariable Long id,
            HttpServletRequest request) {
        Long riderId = getRiderId(request);
        riderService.pickupRefundOrder(riderId, id);
        return Result.success("取货成功");
    }

    @Operation(summary = "完成退货取货", description = "骑手已将商品送回商家，商家确认收货")
    @PutMapping("/refund-pickup/complete/{id}")
    public Result<String> completeRefundPickup(
            @PathVariable Long id,
            HttpServletRequest request) {
        Long riderId = getRiderId(request);
        riderService.completeRefundPickup(riderId, id);
        return Result.success("退货已完成");
    }

    @Operation(summary = "更新骑手资料", description = "更新骑手的个人资料信息")
    @PutMapping("/profile")
    public Result<String> updateProfile(
            @RequestBody Map<String, String> params,
            HttpServletRequest request) {
        Long riderId = getRiderId(request);
        riderService.updateRiderProfile(riderId, params);
        return Result.success("更新成功");
    }

    @Operation(summary = "提现申请", description = "骑手提交收入提现申请")
    @PostMapping("/withdraw")
    public Result<String> withdraw(
            @RequestBody Map<String, Object> params,
            HttpServletRequest request) {
        Long riderId = getRiderId(request);
        java.math.BigDecimal amount = new java.math.BigDecimal(params.get("amount").toString());
        riderService.withdraw(riderId, amount);
        return Result.success("提现申请已提交");
    }
}