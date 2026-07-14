package com.sky.util;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Redis 缓存工具类
 * <p>
 * 提供 Redis 批量扫描 Key、按前缀删除缓存等便捷操作。
 * </p>
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RedisCacheUtil {

    private final RedisTemplate<String, Object> redisTemplate;

    public Set<String> scanKeys(String pattern) {
        Set<String> keys = new java.util.HashSet<>();
        try (var connection = redisTemplate.getConnectionFactory().getConnection()) {
            var scanOptions = org.springframework.data.redis.core.ScanOptions.scanOptions()
                    .match(pattern)
                    .count(100)
                    .build();
            var cursor = connection.keyCommands().scan(scanOptions);
            while (cursor.hasNext()) {
                keys.add(new String(cursor.next()));
            }
        } catch (Exception e) {
            log.warn("SCAN扫描失败，降级使用keys: {}", e.getMessage());
            keys.addAll(redisTemplate.keys(pattern));
        }
        return keys;
    }

    public void deleteByPattern(String pattern) {
        Set<String> keys = scanKeys(pattern);
        if (!keys.isEmpty()) {
            redisTemplate.delete(keys);
            log.debug("清理缓存: pattern={}, count={}", pattern, keys.size());
        }
    }

    public void setWithExpire(String key, Object value, long timeout, TimeUnit unit) {
        redisTemplate.opsForValue().set(key, value, timeout, unit);
    }
}
