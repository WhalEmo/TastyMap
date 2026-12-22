package com.beem.TastyMap.scanability.cache;

import com.beem.TastyMap.scanability.model.ScanDecision;
import java.time.Clock;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class InMemoryScanDecisionCache implements ScanDecisionCachePort {

    private static final int DEFAULT_MAX_ENTRIES = 10_000;

    private final int maxEntries;
    private final Clock clock;
    private final Object lock = new Object();
    private final Map<String, CacheEntry> entries;

    public InMemoryScanDecisionCache() {
        this(DEFAULT_MAX_ENTRIES, Clock.systemUTC());
    }

    public InMemoryScanDecisionCache(int maxEntries) {
        this(maxEntries, Clock.systemUTC());
    }

    public InMemoryScanDecisionCache(int maxEntries, Clock clock) {
        if (maxEntries <= 0) {
            throw new IllegalArgumentException("maxEntries must be positive");
        }
        this.maxEntries = maxEntries;
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
        this.entries = new LinkedHashMap<>(Math.min(maxEntries, 256), 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, CacheEntry> eldest) {
                return size() > InMemoryScanDecisionCache.this.maxEntries;
            }
        };
    }

    @Override
    public Optional<ScanDecision> get(String key) {
        if (key == null || key.isBlank()) {
            return Optional.empty();
        }

        long nowMillis = clock.millis();
        synchronized (lock) {
            CacheEntry entry = entries.get(key);
            if (entry == null) {
                return Optional.empty();
            }
            if (nowMillis >= entry.expiresAtMillis()) {
                entries.remove(key);
                return Optional.empty();
            }
            return Optional.of(entry.decision());
        }
    }

    @Override
    public void put(String key, ScanDecision decision, long ttlSeconds) {
        if (key == null || key.isBlank() || decision == null || ttlSeconds <= 0L) {
            return;
        }

        long nowMillis = clock.millis();
        long expiresAtMillis = computeExpiresAtMillis(nowMillis, ttlSeconds);

        synchronized (lock) {
            if (entries.size() >= maxEntries && !entries.containsKey(key)) {
                evictExpiredEntries(nowMillis);
            }
            entries.put(key, new CacheEntry(decision, expiresAtMillis));
        }
    }

    private void evictExpiredEntries(long nowMillis) {
        Iterator<Map.Entry<String, CacheEntry>> iterator = entries.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, CacheEntry> entry = iterator.next();
            if (nowMillis >= entry.getValue().expiresAtMillis()) {
                iterator.remove();
            }
        }
    }

    private long computeExpiresAtMillis(long nowMillis, long ttlSeconds) {
        long maxTtlMillis = Long.MAX_VALUE - nowMillis;
        if (ttlSeconds > maxTtlMillis / 1000L) {
            return Long.MAX_VALUE;
        }
        return nowMillis + (ttlSeconds * 1000L);
    }

    private record CacheEntry(ScanDecision decision, long expiresAtMillis) {
    }
}
