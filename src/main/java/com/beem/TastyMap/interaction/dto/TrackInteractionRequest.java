package com.beem.TastyMap.interaction.dto;

import com.beem.TastyMap.interaction.model.InteractionEventType;
import com.beem.TastyMap.interaction.model.InteractionSource;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record TrackInteractionRequest(
        @NotBlank(message = "placeId must not be blank")
        @Size(max = 128, message = "placeId must not exceed 128 characters")
        String placeId,

        @NotNull(message = "eventType must not be null")
        InteractionEventType eventType,

        @NotNull(message = "source must not be null")
        InteractionSource source,

        @Size(max = 64, message = "requestId must not exceed 64 characters")
        String requestId,

        @PositiveOrZero(message = "distanceKm must be zero or positive")
        Double distanceKm
) {
}
