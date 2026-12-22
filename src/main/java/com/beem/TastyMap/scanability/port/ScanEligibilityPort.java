package com.beem.TastyMap.scanability.port;

import com.beem.TastyMap.scanability.model.ScanDecision;

public interface ScanEligibilityPort {

    ScanDecision evaluate(double lat, double lng, Double radiusMeters);
}
