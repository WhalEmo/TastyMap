package com.beem.TastyMap.scanability.model;

public record GeocodeSummary(
        String countryCode,
        String adminArea,
        String locality,
        boolean waterOrMarine,
        boolean protectedForestOrPark
) {
}
