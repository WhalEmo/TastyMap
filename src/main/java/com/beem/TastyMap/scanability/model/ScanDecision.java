package com.beem.TastyMap.scanability.model;

public record ScanDecision(
        ScanDecisionStatus status,
        String reason,
        double confidence,
        long ttlSeconds
) {
}
