package com.beem.TastyMap.rag.event;

public record PlaceReindexEvent(
        Long placeDbId,
        String reason
) {}