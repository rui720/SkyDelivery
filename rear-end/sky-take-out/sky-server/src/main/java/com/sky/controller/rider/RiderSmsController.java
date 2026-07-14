package com.sky.controller.rider;

import com.sky.tool.Result;
import com.sky.util.SmsUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 骑手端短信验证码控制器
 * <p>
 * 提供发送短信验证码功能，用于骑手手机号登录验证。
 * </p>
 */
@Slf4j
@RestController
@RequestMapping("/api/rider/sms")
@RequiredArgsConstructor
@Tag(name = "骑手端-短信验证码", description = "骑手端发送短信验证码，用于手机号登录验证")
public class RiderSmsController {

    private final SmsUtil smsUtil;
    private final StringRedisTemplate redisTemplate;

    @Operation(summary = "发送验证码", description = "向指定手机号发送登录验证码，验证码有效期5分钟")
    @PostMapping("/send-code")
    public Result<String> sendCode(@RequestBody Map<String, String> body) {
        String phone = body.get("phone");
        if (phone == null || !phone.matches("^1[3-9]\\d{9}$")) {
            return Result.error("手机号格式错误");
        }

        String code = String.valueOf((int) ((Math.random() * 9 + 1) * 100000));
        redisTemplate.opsForValue().set("sms:code:" + phone, code, 5, TimeUnit.MINUTES);

        boolean sent = smsUtil.sendVerificationCode(phone, code);
        if (sent) {
            log.info("骑手端验证码已发送: phone={}, code={}", phone, code);
            return Result.success("验证码已发送");
        } else {
            return Result.error("验证码发送失败，请稍后重试");
        }
    }
}