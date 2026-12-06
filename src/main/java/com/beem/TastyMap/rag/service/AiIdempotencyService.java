package com.beem.TastyMap.rag.service;

import com.beem.TastyMap.redis.RedisCacheService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AiIdempotencyService {

    private static final Logger log = LoggerFactory.getLogger(AiIdempotencyService.class);
    private static final long LOCK_TTL_SECONDS = 90L;

    private final RedisCacheService redisCacheService;

    public AiIdempotencyService(RedisCacheService redisCacheService) {
        this.redisCacheService = redisCacheService;
    }

    private String lockKey(Long userId, String clientMessageId) {
        return "ai:idempotency:lock:" + userId + ":" + clientMessageId;
    }

    /**
     * Kilit alınabilirse true, aynı mesaj zaten işleniyorsa false döner.
     */
    public boolean tryAcquireLock(Long userId, String clientMessageId) {
        if (clientMessageId == null || clientMessageId.isBlank()) {
            return true;
        }
        try {
            Boolean acquired = redisCacheService.setIfAbsent(
                    lockKey(userId, clientMessageId),
                    "PROCESSING",
                    LOCK_TTL_SECONDS
            );
            return Boolean.TRUE.equals(acquired);
        } catch (Exception e) {
            log.warn("Idempotency kilidi alınırken Redis hatası (fail-open): {}", e.getMessage());
            return true;
        }
    }

    public void releaseLock(Long userId, String clientMessageId) {
        if (clientMessageId == null || clientMessageId.isBlank()) {
            return;
        }
        try {
            redisCacheService.delete(lockKey(userId, clientMessageId));
        } catch (Exception e) {
            log.warn("Idempotency kilidi bırakılırken Redis hatası: {}", e.getMessage());
        }
    }

    public boolean isLocked(Long userId, String clientMessageId) {
        if (clientMessageId == null || clientMessageId.isBlank()) return false;
        return redisCacheService.exists(lockKey(userId, clientMessageId));
    }
}