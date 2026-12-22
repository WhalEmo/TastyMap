package com.beem.TastyMap.scanability.dto;

import jakarta.validation.constraints.NotNull;

public record ScanEligibilityQuery(
        @NotNull(message = "lat must not be null")
        Double lat,

        @NotNull(message = "lng must not be null")
        Double lng,

        Double radiusMeters
) {
}
