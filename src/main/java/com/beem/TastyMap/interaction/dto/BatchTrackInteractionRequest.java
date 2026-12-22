package com.beem.TastyMap.interaction.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record BatchTrackInteractionRequest(
        @NotEmpty(message = "events must not be empty")
        @Size(max = 50, message = "events must contain at most 50 items")
        List<@Valid @NotNull(message = "event item must not be null") TrackInteractionRequest> events
) {
}
