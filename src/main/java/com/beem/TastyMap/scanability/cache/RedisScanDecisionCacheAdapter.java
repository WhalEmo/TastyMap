package com.beem.TastyMap.scanability.cache;

import com.beem.TastyMap.redis.RedisCacheService;
import com.beem.TastyMap.scanability.model.ScanDecision;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RedisScanDecisionCacheAdapter implements ScanDecisionCachePort {

    private static final Logger log = LoggerFactory.getLogger(RedisScanDecisionCacheAdapter.class);

    private final RedisCacheService redisCacheService;

    public RedisScanDecisionCacheAdapter(RedisCacheService redisCacheService) {
        this.redisCacheService = Objects.requireNonNull(redisCacheService, "redisCacheService must not be null");
    }

    @Override
    public Optional<ScanDecision> get(String key) {
        if (key == null || key.isBlank()) {
            return Optional.empty();
        }

        try {
            ScanDecision cached = redisCacheService.get(key, ScanDecision.class);
            return Optional.ofNullable(cached);
        } catch (Exception ex) {
            log.warn("Redis cache read failed for scanability key={}; falling back to evaluation", key, ex);
            return Optional.empty();
        }
    }

    @Override
    public void put(String key, ScanDecision decision, long ttlSeconds) {
        if (key == null || key.isBlank() || decision == null || ttlSeconds <= 0L) {
            return;
        }

        try {
            redisCacheService.setQuietly(key, decision, ttlSeconds);
        } catch (Exception ex) {
            log.warn("Redis cache write failed for scanability key={}, ttlSeconds={}", key, ttlSeconds, ex);
        }
    }
}
