package com.sky.aspect;

import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Arrays;
import java.util.List;

/**
 * 登录限流切面，限制同一ip用户在一个时间段频繁尝试登录
 * 使用 Lua 脚本实现原子操作，避免竞态条件
 */
@Aspect
@Component
@Slf4j
@RequiredArgsConstructor
public class LoginRateLimiterAspect {

    private final StringRedisTemplate redisTemplate;

    private static final int MAX_ATTEMPTS = 5;
    private static final long LOCK_DURATION_MINUTES = 15;
    private static final long WINDOW_SECONDS = 300;

    /**
     * Lua 脚本：原子化检查并增加登录失败次数
     * KEYS[1] = lockKey (锁定键)
     * KEYS[2] = countKey (计数键)
     * ARGV[1] = maxAttempts (最大尝试次数)
     * ARGV[2] = lockDuration (锁定时长，秒)
     * ARGV[3] = windowSeconds (窗口时长，秒)
     * 返回值：
     *   -1: 已被锁定
     *   -2: 超过最大尝试次数，已锁定
     *   >=0: 当前失败次数
     */
    private static final String CHECK_AND_INCREMENT_SCRIPT =
            "local lockKey = KEYS[1]\n" +
            "local countKey = KEYS[2]\n" +
            "local maxAttempts = tonumber(ARGV[1])\n" +
            "local lockDuration = tonumber(ARGV[2])\n" +
            "local windowSeconds = tonumber(ARGV[3])\n" +
            "\n" +
            "if redis.call('EXISTS', lockKey) == 1 then\n" +
            "    return -1\n" +
            "end\n" +
            "\n" +
            "local attempts = tonumber(redis.call('GET', countKey) or '0')\n" +
            "if attempts >= maxAttempts then\n" +
            "    redis.call('SETEX', lockKey, lockDuration, '1')\n" +
            "    redis.call('DEL', countKey)\n" +
            "    return -2\n" +
            "end\n" +
            "\n" +
            "local newCount = redis.call('INCR', countKey)\n" +
            "if newCount == 1 then\n" +
            "    redis.call('EXPIRE', countKey, windowSeconds)\n" +
            "end\n" +
            "\n" +
            "return newCount";

    private final DefaultRedisScript<Long> redisScript = new DefaultRedisScript<>();

    @PostConstruct
    public void initScript() {
        this.redisScript.setScriptText(CHECK_AND_INCREMENT_SCRIPT);
        this.redisScript.setResultType(Long.class);
    }

    @Around("execution(* com.sky.controller.admin.AuthController.login(..)) " +
            "|| execution(* com.sky.controller.user.UserLoginController.phoneLogin(..))")
    public Object checkRateLimit(ProceedingJoinPoint joinPoint) throws Throwable {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
        String ip = getClientIp(request);
        String lockKey = "login:lock:" + ip;
        String countKey = "login:count:" + ip;

        List<String> keys = Arrays.asList(lockKey, countKey);
        Long result = redisTemplate.execute(
                redisScript,
                keys,
                String.valueOf(MAX_ATTEMPTS),
                String.valueOf(LOCK_DURATION_MINUTES * 60),
                String.valueOf(WINDOW_SECONDS)
        );

        if (result == null) {
            throw new RuntimeException("限流检查失败，请稍后再试");
        }

        if (result == -1) {
            long ttl = redisTemplate.getExpire(lockKey);
            log.warn("登录限流: IP={} 已被锁定，剩余 {} 秒", ip, ttl);
            throw new RuntimeException("登录尝试过于频繁，请 " + (ttl / 60 + 1) + " 分钟后再试");
        }

        if (result == -2) {
            log.warn("登录限流: IP={} 登录失败次数过多，已锁定 {} 分钟", ip, LOCK_DURATION_MINUTES);
            throw new RuntimeException("登录尝试过于频繁，请 " + LOCK_DURATION_MINUTES + " 分钟后再试");
        }

        try {
            Object res = joinPoint.proceed();
            redisTemplate.delete(countKey);
            return res;
        } catch (Exception e) {
            log.warn("登录限流: IP={} 登录失败，第 {} 次", ip, result);
            throw e;
        }
    }

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}