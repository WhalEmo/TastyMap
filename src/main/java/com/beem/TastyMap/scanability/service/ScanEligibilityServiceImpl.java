package com.beem.TastyMap.scanability.service;

import com.beem.TastyMap.scanability.cache.ScanDecisionCachePort;
import com.beem.TastyMap.scanability.config.ScanabilityProperties;
import com.beem.TastyMap.scanability.model.GeocodeSummary;
import com.beem.TastyMap.scanability.model.ScanDecision;
import com.beem.TastyMap.scanability.model.ScanDecisionStatus;
import com.beem.TastyMap.scanability.port.LandMaskPort;
import com.beem.TastyMap.scanability.port.ReverseGeocodePort;
import com.beem.TastyMap.scanability.port.ScanEligibilityPort;
import com.beem.TastyMap.scanability.port.SettlementMaskPort;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

@Service
public class ScanEligibilityServiceImpl implements ScanEligibilityPort {

    private static final Logger log = LoggerFactory.getLogger(ScanEligibilityServiceImpl.class);

    private static final double MIN_LATITUDE = -90.0;
    private static final double MAX_LATITUDE = 90.0;
    private static final double MIN_LONGITUDE = -180.0;
    private static final double MAX_LONGITUDE = 180.0;

    private final ScanDecisionCachePort cachePort;
    private final ObjectProvider<LandMaskPort> landMaskPortProvider;
    private final ObjectProvider<SettlementMaskPort> settlementMaskPortProvider;
    private final ObjectProvider<ReverseGeocodePort> reverseGeocodePortProvider;
    private final GridKeyGenerator gridKeyGenerator;
    private final ScanabilityProperties properties;

    public ScanEligibilityServiceImpl(
            ScanDecisionCachePort cachePort,
            ObjectProvider<LandMaskPort> landMaskPortProvider,
            ObjectProvider<SettlementMaskPort> settlementMaskPortProvider,
            ObjectProvider<ReverseGeocodePort> reverseGeocodePortProvider,
            GridKeyGenerator gridKeyGenerator,
            ScanabilityProperties properties
    ) {
        this.cachePort = Objects.requireNonNull(cachePort, "cachePort must not be null");
        this.landMaskPortProvider = Objects.requireNonNull(
                landMaskPortProvider,
                "landMaskPortProvider must not be null"
        );
        this.settlementMaskPortProvider = Objects.requireNonNull(
                settlementMaskPortProvider,
                "settlementMaskPortProvider must not be null"
        );
        this.reverseGeocodePortProvider = Objects.requireNonNull(
                reverseGeocodePortProvider,
                "reverseGeocodePortProvider must not be null"
        );
        this.gridKeyGenerator = Objects.requireNonNull(gridKeyGenerator, "gridKeyGenerator must not be null");
        this.properties = Objects.requireNonNull(properties, "properties must not be null");
    }

    @Override
    public ScanDecision evaluate(double lat, double lng, Double radiusMeters) {
        if (!isValidCoordinate(lat, lng)) {
            return new ScanDecision(
                    ScanDecisionStatus.SKIP_SCAN,
                    "INVALID_COORDINATES",
                    1.0,
                    0L
            );
        }

        if (radiusMeters != null && (!Double.isFinite(radiusMeters) || radiusMeters <= 0.0)) {
            return new ScanDecision(
                    ScanDecisionStatus.SKIP_SCAN,
                    "INVALID_RADIUS_METERS",
                    1.0,
                    0L
            );
        }

        ScanDecision landMaskDecision = evaluateLandMask(lat, lng);
        if (landMaskDecision != null) {
            return landMaskDecision;
        }

        String gridKey = gridKeyGenerator.generateKey(lat, lng);

        Optional<ScanDecision> cachedDecision = cachePort.get(gridKey);
        if (cachedDecision != null && cachedDecision.isPresent()) {
            return cachedDecision.get();
        }

        ScanDecision decision = evaluateSettlementAndGeocode(lat, lng, radiusMeters, gridKey);
        cachePort.put(gridKey, decision, decision.ttlSeconds());
        return decision;
    }

    private ScanDecision evaluateLandMask(double lat, double lng) {
        LandMaskPort landMaskPort = landMaskPortProvider.getIfAvailable();
        if (landMaskPort == null) {
            return null;
        }

        boolean land;
        try {
            land = landMaskPort.isLand(lat, lng);
        } catch (Exception ex) {
            log.warn(
                    "LandMaskPort failed for (lat={}, lng={}); applying fail-open decision",
                    lat,
                    lng,
                    ex
            );
            return new ScanDecision(
                    ScanDecisionStatus.ALLOW_SCAN,
                    "LAND_MASK_ERROR_FAIL_OPEN",
                    0.25,
                    properties.getFailOpenTtlSeconds()
            );
        }

        if (!land) {
            return new ScanDecision(
                    ScanDecisionStatus.SKIP_SCAN,
                    "LAND_MASK_WATER_AREA",
                    0.98,
                    properties.getWaterSkipTtlSeconds()
            );
        }

        return null;
    }

    private ScanDecision evaluateSettlementAndGeocode(
            double lat,
            double lng,
            Double radiusMeters,
            String gridKey
    ) {
        SettlementMaskPort settlementMaskPort = settlementMaskPortProvider.getIfAvailable();
        if (settlementMaskPort == null) {
            return evaluateViaReverseGeocode(lat, lng, gridKey);
        }

        double score;
        try {
            score = settlementMaskPort.habitationScore(lat, lng, radiusMeters);
        } catch (Exception ex) {
            log.warn(
                    "SettlementMaskPort failed for gridKey={} (lat={}, lng={}, radiusMeters={}); "
                            + "applying fail-open decision",
                    gridKey,
                    lat,
                    lng,
                    radiusMeters,
                    ex
            );
            return new ScanDecision(
                    ScanDecisionStatus.ALLOW_SCAN,
                    "SETTLEMENT_MASK_ERROR_FAIL_OPEN",
                    0.25,
                    properties.getFailOpenTtlSeconds()
            );
        }

        if (!Double.isFinite(score) || score < 0.0 || score > 1.0) {
            log.warn(
                    "SettlementMaskPort returned out-of-range score={} for gridKey={} (lat={}, lng={}); "
                            + "applying fail-open decision",
                    score,
                    gridKey,
                    lat,
                    lng
            );
            return new ScanDecision(
                    ScanDecisionStatus.ALLOW_SCAN,
                    "SETTLEMENT_MASK_INVALID_SCORE_FAIL_OPEN",
                    0.25,
                    properties.getFailOpenTtlSeconds()
            );
        }

        ScanabilityProperties.Settlement settlementConfig = properties.getSettlement();
        double skipThreshold = settlementConfig.getSkipThreshold();
        double allowThreshold = Math.max(skipThreshold, settlementConfig.getAllowThreshold());

        if (score < skipThreshold) {
            return new ScanDecision(
                    ScanDecisionStatus.SKIP_SCAN,
                    "UNINHABITED_OR_REMOTE_AREA",
                    0.90,
                    settlementConfig.getRemoteSkipTtlSeconds()
            );
        }

        ReverseGeocodePort reverseGeocodePort = reverseGeocodePortProvider.getIfAvailable();
        if (score >= allowThreshold) {
            if (reverseGeocodePort == null) {
                double rawConfidence = Math.min(0.95, Math.max(0.75, score));
                double confidence = Math.round(rawConfidence * 100.0) / 100.0;
                return new ScanDecision(
                        ScanDecisionStatus.ALLOW_SCAN,
                        "SETTLEMENT_MASK_POPULATED",
                        confidence,
                        properties.getSettledAllowTtlSeconds()
                );
            }
            return evaluateWithReverseGeocodePort(reverseGeocodePort, lat, lng, gridKey);
        }

        if (reverseGeocodePort != null) {
            return evaluateWithReverseGeocodePort(reverseGeocodePort, lat, lng, gridKey);
        }

        return new ScanDecision(
                ScanDecisionStatus.DEFER_LOW_PRIORITY,
                "SETTLEMENT_MASK_LOW_DENSITY",
                0.65,
                properties.getUnsettledDeferTtlSeconds()
        );
    }

    private ScanDecision evaluateViaReverseGeocode(double lat, double lng, String gridKey) {
        ReverseGeocodePort reverseGeocodePort = reverseGeocodePortProvider.getIfAvailable();
        if (reverseGeocodePort == null) {
            return new ScanDecision(
                    ScanDecisionStatus.ALLOW_SCAN,
                    "REVERSE_GEOCODER_UNAVAILABLE_FAIL_OPEN",
                    0.30,
                    properties.getFailOpenTtlSeconds()
            );
        }
        return evaluateWithReverseGeocodePort(reverseGeocodePort, lat, lng, gridKey);
    }

    private ScanDecision evaluateWithReverseGeocodePort(
            ReverseGeocodePort reverseGeocodePort,
            double lat,
            double lng,
            String gridKey
    ) {
        Optional<GeocodeSummary> geocodeResult;
        try {
            geocodeResult = reverseGeocodePort.reverseGeocode(lat, lng);
        } catch (Exception ex) {
            log.warn(
                    "ReverseGeocodePort failed for gridKey={} (lat={}, lng={}); applying fail-open decision",
                    gridKey,
                    lat,
                    lng,
                    ex
            );
            return new ScanDecision(
                    ScanDecisionStatus.ALLOW_SCAN,
                    "REVERSE_GEOCODER_ERROR_FAIL_OPEN",
                    0.25,
                    properties.getFailOpenTtlSeconds()
            );
        }

        if (geocodeResult == null || geocodeResult.isEmpty()) {
            return new ScanDecision(
                    ScanDecisionStatus.ALLOW_SCAN,
                    "GEOCODE_EMPTY_FAIL_OPEN",
                    0.35,
                    properties.getFailOpenTtlSeconds()
            );
        }

        return applyGeocodeRules(geocodeResult.get());
    }

    private ScanDecision applyGeocodeRules(GeocodeSummary summary) {
        if (summary.waterOrMarine()) {
            return new ScanDecision(
                    ScanDecisionStatus.SKIP_SCAN,
                    "WATER_OR_MARINE_AREA",
                    0.95,
                    properties.getWaterSkipTtlSeconds()
            );
        }

        if (hasText(summary.locality())) {
            return new ScanDecision(
                    ScanDecisionStatus.ALLOW_SCAN,
                    "SETTLED_LOCALITY_DETECTED",
                    0.92,
                    properties.getSettledAllowTtlSeconds()
            );
        }

        if (hasText(summary.adminArea())) {
            return new ScanDecision(
                    ScanDecisionStatus.ALLOW_SCAN,
                    "SETTLED_ADMIN_AREA_DETECTED",
                    0.82,
                    properties.getSettledAllowTtlSeconds()
            );
        }

        if (summary.protectedForestOrPark()) {
            return new ScanDecision(
                    ScanDecisionStatus.DEFER_LOW_PRIORITY,
                    "PROTECTED_FOREST_OR_PARK_WITHOUT_SETTLEMENT",
                    0.85,
                    properties.getProtectedAreaTtlSeconds()
            );
        }

        if (hasText(summary.countryCode())) {
            return new ScanDecision(
                    ScanDecisionStatus.DEFER_LOW_PRIORITY,
                    "UNSETTLED_AREA_WITHOUT_LOCALITY",
                    0.65,
                    properties.getUnsettledDeferTtlSeconds()
            );
        }

        return new ScanDecision(
                ScanDecisionStatus.ALLOW_SCAN,
                "GEOCODE_INSUFFICIENT_METADATA_FAIL_OPEN",
                0.35,
                properties.getFailOpenTtlSeconds()
        );
    }

    private boolean isValidCoordinate(double lat, double lng) {
        return Double.isFinite(lat)
                && Double.isFinite(lng)
                && lat >= MIN_LATITUDE
                && lat <= MAX_LATITUDE
                && lng >= MIN_LONGITUDE
                && lng <= MAX_LONGITUDE;
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
