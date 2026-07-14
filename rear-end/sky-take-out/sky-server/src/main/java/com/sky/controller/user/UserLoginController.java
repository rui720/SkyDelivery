package com.sky.controller.user;

import com.sky.util.JwtUtil;
import com.sky.entity.User;
import com.sky.service.UserService;
import com.sky.tool.Result;
import com.sky.util.WechatUtil;
import com.sky.vo.user.PhoneLoginDTO;
import com.sky.vo.user.UserLoginDTO;
import com.sky.vo.user.UserLoginVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 用户端登录控制器
 * <p>
 * 提供 C 端用户微信登录、手机号快捷登录功能。
 * 登录时通过微信临时 code 换取 openid，使用 JWT 生成 Token。
 * </p>
 */
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "C端-登录认证", description = "微信登录、手机号快捷登录、获取用户信息")
public class UserLoginController {

    private final UserService userService;
    private final JwtUtil jwtUtil;
    private final StringRedisTemplate redisTemplate;
    private final WechatUtil wechatUtil;

    @Operation(summary = "微信登录", description = "通过微信临时 code 换取 openid，自动注册新用户")
    @PostMapping("/wx/login")
    public Result<UserLoginVO> wxLogin(@RequestBody UserLoginDTO dto) {
        String code = dto.getCode();
        log.info("微信登录，code: {}", code);

        String openid = wechatUtil.getOpenid(code);

        User user = null;
        try {
            user = userService.lambdaQuery().eq(User::getOpenid, openid).one();
        } catch (Exception e) {
            log.error("查询用户失败", e);
        }

        if (user == null) {
            user = new User();
            user.setOpenid(openid);
            user.setName("微信用户");
            user.setAvatar("avatar/user-default.png");
            user.setCreateTime(LocalDateTime.now());
            userService.save(user);
            log.info("新用户注册，openid: {}, id: {}", openid, user.getId());
        }

        String token = jwtUtil.generateUserToken(user.getId(), user.getOpenid(), user.getName());

        UserLoginVO vo = new UserLoginVO();
        vo.setId(user.getId());
        vo.setOpenid(user.getOpenid());
        vo.setName(user.getName());
        vo.setPhone(user.getPhone());
        vo.setToken(token);

        return Result.success(vo);
    }

    @Operation(summary = "手机号登录", description = "通过手机号+验证码登录，自动注册新用户")
    @PostMapping("/phone/login")
    public Result<UserLoginVO> phoneLogin(@RequestBody PhoneLoginDTO dto) {
        String phone = dto.getPhone();
        String code = dto.getCode();

        if (phone == null || phone.isEmpty()) {
            return Result.error("手机号不能为空");
        }

        if (!phone.matches("^1[3-9]\\d{9}$")) {
            return Result.error("手机号格式错误");
        }

        if (code == null || code.isEmpty()) {
            return Result.error("验证码不能为空");
        }

        String cachedCode = redisTemplate.opsForValue().get("sms:code:" + phone);
        if (cachedCode == null || !cachedCode.equals(code)) {
            return Result.error("验证码错误或已过期");
        }

        redisTemplate.delete("sms:code:" + phone);

        User user = null;
        try {
            user = userService.lambdaQuery().eq(User::getPhone, phone).one();
        } catch (Exception e) {
            log.error("查询用户失败", e);
        }

        if (user == null) {
            user = new User();
            user.setPhone(phone);
            user.setName("用户" + phone.substring(7));
            user.setOpenid("phone_" + phone);
            user.setAvatar("avatar/user-default.png");
            user.setCreateTime(LocalDateTime.now());
            userService.save(user);
        }

        String token = jwtUtil.generateUserToken(user.getId(), user.getOpenid(), user.getName());

        UserLoginVO vo = new UserLoginVO();
        vo.setId(user.getId());
        vo.setOpenid(user.getOpenid());
        vo.setName(user.getName());
        vo.setPhone(user.getPhone());
        vo.setToken(token);

        return Result.success(vo);
    }

    @Operation(summary = "获取当前用户信息", description = "根据 Token 获取用户基本信息")
    @GetMapping("/user-info")
    public Result<Map<String, Object>> getUserInfo(@RequestHeader(value = "Authorization", required = false) String token) {
        if (token == null) {
            return Result.error(401, "未登录");
        }
        token = extractToken(token);

        Long userId = jwtUtil.getUserId(token);
        String type = jwtUtil.getTokenType(token);
        if (!"user".equals(type)) {
            return Result.error(403, "无效的用户Token");
        }

        User user = userService.getById(userId);
        if (user == null) {
            return Result.error(404, "用户不存在");
        }

        Map<String, Object> info = new HashMap<>();
        info.put("id", user.getId());
        info.put("name", user.getName());
        info.put("phone", user.getPhone());
        info.put("avatar", user.getAvatar());
        return Result.success(info);
    }

    private String extractToken(String token) {
        if (token == null) return null;
        if (token.startsWith("Bearer ")) {
            return token.substring(7);
        }
        return token;
    }
}