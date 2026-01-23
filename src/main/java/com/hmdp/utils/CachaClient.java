package com.hmdp.utils;

import cn.hutool.core.thread.DelegatedExecutorService;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.hmdp.entity.Shop;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

@Component
@Slf4j
public class CachaClient {

    private static final ExecutorService CACHE_REBUILD_EXECUTOR = Executors.newFixedThreadPool(10);

    private final StringRedisTemplate stringRedisTemplate;

    public CachaClient(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    public void set(String key, Object value, Long time, TimeUnit timeUnit) {
        String json = JSONUtil.toJsonStr(value);
        stringRedisTemplate.opsForValue().set(key, json, time, timeUnit);
    }

    public void setWithLogicalExpire(String key, Object value, Long time, TimeUnit timeUnit) {
        RedisData redisData = new RedisData();
        redisData.setData(value);
        redisData.setExpireTime(LocalDateTime.now().plusSeconds(timeUnit.toSeconds(time)));

        String json = JSONUtil.toJsonStr(redisData);
        stringRedisTemplate.opsForValue().set(key, json);
    }

    public <R, ID> R queryWithPassThrough(String keyPrefix, ID id, Class<R> clazz, Function<ID, R> dbFallback, Long ttl, TimeUnit timeUnit) {
        String key = keyPrefix + id;
        String json = stringRedisTemplate.opsForValue().get(key);
        if (StrUtil.isNotBlank(json)) {
            return JSONUtil.toBean(json, clazz);
        }
        // 是数据库不存在而插入的空值
        if (json != null) {
            return null;
        }

        // 查数据库，存在，缓存并返回；不存在，则缓存""，返回 null
        R result = dbFallback.apply(id);
        // 不存在
        if (result == null) {
            stringRedisTemplate.opsForValue().set(key, "", RedisConstants.CACHE_NULL_TTL, TimeUnit.MINUTES);
            return null;
        }
        // 存在
        this.set(key, result, ttl, timeUnit);
        return result;
    }

    public <R, ID> R queryWithLogicalExpired(String keyPrefix, String lockKeyPrefix, ID id, Class<R> clazz, Function<ID, R> dbFallback, Long ttl, TimeUnit timeUnit) {
        String key = keyPrefix + id;
        String json = stringRedisTemplate.opsForValue().get(key);
        // 缓存未命中直接返回 null（不用考虑缓存穿透）
        if (StrUtil.isBlank(json)) {
            return null;
        }

        // 命中，转换对象
        RedisData redisData = JSONUtil.toBean(json, RedisData.class);
        R result = JSONUtil.toBean((JSONObject) redisData.getData(), clazz);
        LocalDateTime expireTime = redisData.getExpireTime();

        // 判断是否逻辑过期
        if (expireTime.isAfter(LocalDateTime.now())) {
            // 这里注意是 after，是要当前的时间“超过了”设置的过期时间，才是失效
            return result;
        }

        // 过期，尝试获取锁
        String lockKey = lockKeyPrefix + id;
        boolean isLock = tryLock(lockKey);

        if (isLock) {
            // 成功，开启新线程，新线程处理缓存更新并释放锁
            CACHE_REBUILD_EXECUTOR.submit(() -> {
                try {
                    R resultDB = dbFallback.apply(id);
                    this.setWithLogicalExpire(key, resultDB, ttl, timeUnit);
                } catch (Exception e) {
                    log.error(e.getMessage(), e);
                } finally {
                    // 无论如何都要放锁
                    unlock(lockKey);
                }
            });
        }

        // 失败返回旧值（成功也一样）
        return result;
    }

    private boolean tryLock(String key) {
        Boolean flag = stringRedisTemplate.opsForValue().setIfAbsent(key, "1", RedisConstants.LOCK_SHOP_TTL, TimeUnit.SECONDS);
        return Boolean.TRUE.equals(flag);
    }

    private void unlock(String key) {
        stringRedisTemplate.delete(key);
    }
}
