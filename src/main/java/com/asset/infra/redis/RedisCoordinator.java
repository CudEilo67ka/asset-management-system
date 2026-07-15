package com.asset.infra.redis;

import com.asset.common.BusinessException;
import java.time.Duration;
import java.util.UUID;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class RedisCoordinator {
    private static final DefaultRedisScript<Long> UNLOCK_SCRIPT = new DefaultRedisScript<>(
        "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end", Long.class);

    private final StringRedisTemplate redisTemplate;

    public <T> T withRequiredLock(String key, Duration ttl, Supplier<T> action) {
        String token = UUID.randomUUID().toString();
        try {
            Boolean acquired = redisTemplate.opsForValue().setIfAbsent(key, token, ttl);
            if (!Boolean.TRUE.equals(acquired)) {
                throw new BusinessException(409, "操作正在执行，请勿重复提交");
            }
        } catch (DataAccessException ex) {
            log.warn("Redis lock unavailable: {}", key, ex);
            throw new BusinessException(503, "协调服务暂不可用，请稍后重试");
        }
        try {
            return action.get();
        } finally {
            try {
                redisTemplate.execute(UNLOCK_SCRIPT, java.util.List.of(key), token);
            } catch (DataAccessException ex) {
                log.warn("Redis unlock failed: {}", key, ex);
            }
        }
    }

    public String get(String key) {
        try {
            return redisTemplate.opsForValue().get(key);
        } catch (DataAccessException ex) {
            return null;
        }
    }

    public void put(String key, String value, Duration ttl) {
        try {
            redisTemplate.opsForValue().set(key, value, ttl);
        } catch (DataAccessException ex) {
            log.warn("Redis write degraded: {}", key);
        }
    }

    public boolean allow(String key, int limit, Duration window) {
        try {
            Long count = redisTemplate.opsForValue().increment(key);
            if (count != null && count == 1) {
                redisTemplate.expire(key, window);
            }
            return count != null && count <= limit;
        } catch (DataAccessException ex) {
            return false;
        }
    }

    public void requireRateLimit(String key, int limit, Duration window) {
        try {
            Long count = redisTemplate.opsForValue().increment(key);
            if (count != null && count == 1) redisTemplate.expire(key, window);
            if (count == null || count > limit) throw new BusinessException(429, "请求过于频繁");
        } catch (BusinessException ex) {
            throw ex;
        } catch (DataAccessException ex) {
            throw new BusinessException(503, "AI 限流服务暂不可用");
        }
    }
}
