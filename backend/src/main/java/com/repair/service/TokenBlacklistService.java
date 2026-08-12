package com.repair.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Service
public class TokenBlacklistService {

    private static final String BLACKLIST_PREFIX = "token:blacklist:";

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private final ConcurrentHashMap<String, Long> localBlacklist = new ConcurrentHashMap<>();

    public void addToBlacklist(String token, long expirationMillis) {
        if (expirationMillis <= 0) {
            return;
        }
        try {
            redisTemplate.opsForValue().set(BLACKLIST_PREFIX + token, "1",
                    expirationMillis, TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            localBlacklist.put(token, System.currentTimeMillis() + expirationMillis);
        }
    }

    public boolean isBlacklisted(String token) {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(BLACKLIST_PREFIX + token));
        } catch (Exception e) {
            Long expireAt = localBlacklist.get(token);
            if (expireAt == null) {
                return false;
            }
            if (System.currentTimeMillis() > expireAt) {
                localBlacklist.remove(token);
                return false;
            }
            return true;
        }
    }
}
