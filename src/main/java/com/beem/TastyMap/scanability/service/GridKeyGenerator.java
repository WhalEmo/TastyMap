package com.beem.TastyMap.scanability.service;

import com.beem.TastyMap.scanability.config.ScanabilityProperties;
import java.util.Locale;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class GridKeyGenerator {

    private final String keyPrefix;
    private final int gridScale;
    private final String coordinateFormat;

    public GridKeyGenerator(ScanabilityProperties properties) {
        Objects.requireNonNull(properties, "properties must not be null");
        this.keyPrefix = properties.getCacheKeyPrefix();
        this.gridScale = properties.getGridScale();
        int decimals = Math.max(0, (int) Math.ceil(Math.log10(this.gridScale)));
        this.coordinateFormat = "%." + decimals + "f";
    }

    public String generateKey(double lat, double lng) {
        String latGrid = formatCoordinate(lat);
        String lngGrid = formatCoordinate(lng);
        return keyPrefix + ":" + latGrid + ":" + lngGrid;
    }

    private String formatCoordinate(double coordinate) {
        double rounded = Math.round(coordinate * gridScale) / (double) gridScale;
        if (rounded == 0.0) {
            rounded = 0.0;
        }
        return String.format(Locale.ROOT, coordinateFormat, rounded);
    }
}
