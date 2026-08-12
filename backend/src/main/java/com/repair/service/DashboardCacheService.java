package com.repair.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Service
public class DashboardCacheService {

    private static final String CACHE_PREFIX = "dashboard:";
    private static final long CACHE_TTL_MINUTES = 5;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private final ConcurrentHashMap<String, CacheEntry> localCache = new ConcurrentHashMap<>();

    public void set(String key, Object value) {
        try {
            redisTemplate.opsForValue().set(CACHE_PREFIX + key, value,
                    CACHE_TTL_MINUTES, TimeUnit.MINUTES);
        } catch (Exception e) {
            localCache.put(CACHE_PREFIX + key,
                    new CacheEntry(value, System.currentTimeMillis() + CACHE_TTL_MINUTES * 60_000));
        }
    }

    public Object get(String key) {
        try {
            return redisTemplate.opsForValue().get(CACHE_PREFIX + key);
        } catch (Exception e) {
            CacheEntry entry = localCache.get(CACHE_PREFIX + key);
            if (entry == null) {
                return null;
            }
            if (System.currentTimeMillis() > entry.expireAt) {
                localCache.remove(CACHE_PREFIX + key);
                return null;
            }
            return entry.value;
        }
    }

    public void evictAllCache() {
        try {
            Set<String> keys = redisTemplate.keys(CACHE_PREFIX + "*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
            }
        } catch (Exception e) {
            localCache.keySet().removeIf(k -> k.startsWith(CACHE_PREFIX));
        }
    }

    private static class CacheEntry {
        private final Object value;
        private final long expireAt;

        private CacheEntry(Object value, long expireAt) {
            this.value = value;
            this.expireAt = expireAt;
        }
    }
}
