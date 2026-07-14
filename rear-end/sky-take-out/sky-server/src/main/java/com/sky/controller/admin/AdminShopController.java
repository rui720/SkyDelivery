package com.sky.controller.admin;

import com.sky.annotation.OperationLog;
import com.sky.service.OrderService;
import com.sky.tool.Result;
import com.sky.websocket.OrderWebSocketHandler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 管理端营业状态控制器
 * <p>
 * 提供管理端设置/查询店铺营业状态功能。
 * </p>
 */
@RestController
@RequestMapping("/api/admin/shop")
@RequiredArgsConstructor
@Tag(name = "营业状态管理", description = "设置/查询店铺营业状态")
public class AdminShopController {

    private final RedisTemplate<String, Object> redisTemplate;
    private final OrderWebSocketHandler webSocketHandler;
    private static final String SHOP_STATUS_KEY = "shop:status";

    @Operation(summary = "查询营业状态")
    @GetMapping("/status")
    public Result<Integer> getStatus() {
        Object status = redisTemplate.opsForValue().get(SHOP_STATUS_KEY);
        return Result.success(status != null ? (Integer) status : 1);
    }

    @Operation(summary = "设置营业状态", description = "开启营业或打烊")
    @OperationLog("设置营业状态")
    @PutMapping("/status")
    public Result<String> setStatus(@RequestBody Map<String, Integer> params) {
        Integer status = params.get("status");
        redisTemplate.opsForValue().set(SHOP_STATUS_KEY, status);
        webSocketHandler.sendShopStatusChange(status);
        return Result.success(status == 1 ? "已开始营业" : "已打烊");
    }
}