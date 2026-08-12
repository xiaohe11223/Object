package com.repair.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.repair.entity.ChatMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Service
public class ChatCacheService {

    private static final String CACHE_PREFIX = "chat:history:";
    private static final long CACHE_TTL_MINUTES = 30;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final ConcurrentHashMap<Integer, CacheEntry> localCache = new ConcurrentHashMap<>();

    public List<ChatMessage> getHistory(Integer userId, int limit) {
        try {
            Object cached = redisTemplate.opsForValue().get(CACHE_PREFIX + userId);
            if (cached != null) {
                return objectMapper.convertValue(cached, new TypeReference<List<ChatMessage>>() {});
            }
        } catch (Exception e) {
            CacheEntry entry = localCache.get(userId);
            if (entry != null && !entry.isExpired()) {
                return entry.messages;
            }
        }
        return null;
    }

    public void setHistory(Integer userId, List<ChatMessage> messages) {
        try {
            redisTemplate.opsForValue().set(CACHE_PREFIX + userId, messages,
                    CACHE_TTL_MINUTES, TimeUnit.MINUTES);
        } catch (Exception e) {
            localCache.put(userId, new CacheEntry(messages,
                    System.currentTimeMillis() + CACHE_TTL_MINUTES * 60_000L));
        }
    }

    public void evictHistory(Integer userId) {
        try {
            redisTemplate.delete(CACHE_PREFIX + userId);
        } catch (Exception ignored) {
            // ignore
        }
        localCache.remove(userId);
    }

    private static class CacheEntry {
        private final List<ChatMessage> messages;
        private final long expireAt;

        private CacheEntry(List<ChatMessage> messages, long expireAt) {
            this.messages = messages;
            this.expireAt = expireAt;
        }

        private boolean isExpired() {
            return System.currentTimeMillis() > expireAt;
        }
    }
}
