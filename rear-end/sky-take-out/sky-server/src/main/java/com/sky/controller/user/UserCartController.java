package com.sky.controller.user;

import com.sky.util.UserContext;
import com.sky.service.ShoppingCartService;
import com.sky.tool.Result;
import com.sky.vo.user.UserCartVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 用户端购物车控制器
 * <p>
 * 提供 C 端用户购物车管理：添加商品、修改数量、移除商品、清空购物车、查看列表。
 * 支持 Redis 缓存购物车数据。
 * </p>
 */
@RestController
@RequestMapping("/api/user/cart")
@RequiredArgsConstructor
@Tag(name = "C端-购物车管理", description = "添加商品、修改数量、移除商品、清空购物车")
public class UserCartController {

    private final ShoppingCartService shoppingCartService;
    private final RedisTemplate<String, Object> redisTemplate;
    private final UserContext userContext;

    private String cartKey(Long userId) {
        return "cart:" + userId;
    }

    private void clearCartCache(Long userId) {
        redisTemplate.delete(cartKey(userId));
    }

    @Operation(summary = "查询购物车列表")
    @GetMapping("/list")
    public Result<List<UserCartVO>> list() {
        Long userId = userContext.getCurrentUserId();
        String key = cartKey(userId);
        @SuppressWarnings("unchecked")
        List<UserCartVO> cached = (List<UserCartVO>) redisTemplate.opsForValue().get(key);
        if (cached != null) {
            return Result.success(cached);
        }
        List<UserCartVO> list = shoppingCartService.getListByUserId(userId);
        redisTemplate.opsForValue().set(key, list, 2, TimeUnit.HOURS);
        return Result.success(list);
    }

    @Operation(summary = "添加商品到购物车")
    @PostMapping("/add")
    public Result<String> add(@RequestBody Map<String, Object> params) {
        Long userId = userContext.getCurrentUserId();
        Long dishId = params.get("dishId") != null ? Long.valueOf(params.get("dishId").toString()) : null;
        Long setmealId = params.get("setmealId") != null ? Long.valueOf(params.get("setmealId").toString()) : null;
        String dishFlavor = params.get("dishFlavor") != null ? params.get("dishFlavor").toString() : null;
        Integer number = params.get("number") != null ? Integer.valueOf(params.get("number").toString()) : 1;

        shoppingCartService.addToCart(userId, dishId, setmealId, dishFlavor, number);
        clearCartCache(userId);
        return Result.success("添加成功");
    }

    @Operation(summary = "修改购物车商品数量")
    @PutMapping("/update")
    public Result<String> update(@RequestBody Map<String, Object> params) {
        Long userId = userContext.getCurrentUserId();
        Long id = Long.valueOf(params.get("id").toString());
        Integer number = Integer.valueOf(params.get("number").toString());
        shoppingCartService.updateNumber(id, userId, number);
        clearCartCache(userId);
        return Result.success("更新成功");
    }

    @Operation(summary = "移除购物车商品")
    @DeleteMapping("/remove/{id}")
    public Result<String> remove(@PathVariable Long id) {
        Long userId = userContext.getCurrentUserId();
        shoppingCartService.removeItem(id, userId);
        clearCartCache(userId);
        return Result.success("移除成功");
    }

    @Operation(summary = "清空购物车")
    @DeleteMapping("/clear")
    public Result<String> clear() {
        Long userId = userContext.getCurrentUserId();
        shoppingCartService.clearCart(userId);
        clearCartCache(userId);
        return Result.success("清空成功");
    }
}