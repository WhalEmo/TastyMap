package com.beem.TastyMap.scanability.cache;

import com.beem.TastyMap.scanability.model.ScanDecision;
import java.util.Optional;

public interface ScanDecisionCachePort {

    Optional<ScanDecision> get(String key);

    void put(String key, ScanDecision decision, long ttlSeconds);
}
