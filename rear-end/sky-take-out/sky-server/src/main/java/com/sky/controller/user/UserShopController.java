package com.sky.controller.user;

import com.sky.tool.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.*;

/**
 * 用户端营业状态查询控制器
 * <p>
 * 提供 C 端用户查看店铺当前营业状态。
 * </p>
 */
@RestController
@RequestMapping("/api/user/shop")
@RequiredArgsConstructor
@Tag(name = "C端-营业状态", description = "查看店铺营业状态")
public class UserShopController {

    private final RedisTemplate<String, Object> redisTemplate;
    private static final String SHOP_STATUS_KEY = "shop:status";

    @Operation(summary = "查询营业状态")
    @GetMapping("/status")
    public Result<Integer> getStatus() {
        Object status = redisTemplate.opsForValue().get(SHOP_STATUS_KEY);
        return Result.success(status != null ? (Integer) status : 1);
    }
}