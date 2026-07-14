package com.sky.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * JWT 工具类
 * <p>
 * 提供 JWT Token 的生成、解析和验证功能。
 * 支持为不同角色（admin/user/rider）生成携带不同标识的 Token。
 * 支持 Token 的 Redis 黑名单校验（登出后失效）。
 * </p>
 */
@Component
@Slf4j
public class JwtUtil {

    @Value("${sky.jwt.secret-key}")
    private String secretKey;

    @Value("${sky.jwt.expiration}")
    private Long expiration;

    private final RedisTemplate<String, Object> redisTemplate;

    public JwtUtil(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    private SecretKey getSigningKey() {
        byte[] keyBytes = secretKey.getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateToken(Long userId, String username, String name, Integer role) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("username", username);
        claims.put("name", name);
        claims.put("type", "admin");
        claims.put("role", role);

        return Jwts.builder()
                .claims(claims)//开始逐步添加载荷部分
                .subject(username)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(getSigningKey())//生成头部和签名部分
                .compact();//自动拼接
    }

    public String generateToken(Long userId, String username, String name) {
        return generateToken(userId, username, name, 1);
    }

    public String generateUserToken(Long userId, String openid, String name) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("openid", openid);
        claims.put("name", name);
        claims.put("type", "user");

        return Jwts.builder()
                .claims(claims)
                .subject(String.valueOf(userId))
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(getSigningKey())
                .compact();
    }

    public String generateRiderToken(Long riderId, String name, String phone) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", riderId);
        claims.put("name", name);
        claims.put("phone", phone);
        claims.put("type", "rider");

        return Jwts.builder()
                .claims(claims)
                .subject(String.valueOf(riderId))
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(getSigningKey())
                .compact();
    }

    public Claims parseToken(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (Exception e) {
            log.warn("解析Token失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 解析token，并验证token
     * */
    public boolean validateToken(String token) {
        if (isInBlacklist(token)) {
            log.warn("Token已在黑名单中");
            return false;
        }
        Claims claims = parseToken(token);
        if (claims == null) {
            return false;
        }
        return !claims.getExpiration().before(new Date());
    }

    public Long getUserId(String token) {
        Claims claims = parseToken(token);
        if (claims == null) {
            return null;
        }
        Object userId = claims.get("userId");
        if (userId instanceof Integer) {
            return ((Integer) userId).longValue();
        }
        if (userId instanceof Long) {
            return (Long) userId;
        }
        return null;
    }

    public String getUsername(String token) {
        Claims claims = parseToken(token);
        return claims != null ? claims.getSubject() : null;
    }

    public String getName(String token) {
        Claims claims = parseToken(token);
        return claims != null ? (String) claims.get("name") : null;
    }

    public String getTokenType(String token) {
        Claims claims = parseToken(token);
        return claims != null ? (String) claims.get("type") : null;
    }

    public Integer getRole(String token) {
        Claims claims = parseToken(token);
        if (claims == null) return null;
        Object role = claims.get("role");
        if (role instanceof Integer) return (Integer) role;
        if (role instanceof Number) return ((Number) role).intValue();
        return null;
    }

    public boolean isTokenExpiringSoon(String token) {
        Claims claims = parseToken(token);
        if (claims == null) {
            return true;
        }
        long remaining = claims.getExpiration().getTime() - System.currentTimeMillis();//计算有效时间
        return remaining < expiration / 3;
    }

    public void addToBlacklist(String token) {
        Claims claims = parseToken(token);
        long ttl = claims != null ? (claims.getExpiration().getTime() - System.currentTimeMillis()) / 1000 : 3600;//计算剩余距离过期时间
        if (ttl > 0) {
            redisTemplate.opsForValue().set("blacklist:" + token, "1", ttl, TimeUnit.SECONDS);//分别表示key，value，时长，单位为秒
        }
        log.info("Token已加入Redis黑名单");
    }

    public boolean isInBlacklist(String token) {
        return Boolean.TRUE.equals(redisTemplate.hasKey("blacklist:" + token));
    }

    public void cleanupBlacklist() {
        log.debug("Redis黑名单自动过期，无需手动清理");
    }
}
