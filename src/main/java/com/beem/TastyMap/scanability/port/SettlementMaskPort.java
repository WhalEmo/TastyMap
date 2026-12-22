package com.beem.TastyMap.scanability.port;

public interface SettlementMaskPort {

    double habitationScore(double lat, double lng, Double radiusMeters);
}
