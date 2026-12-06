package com.beem.TastyMap.sse;

public record AiSseBroadcastEvent(
        Long userId,
        String eventName,
        boolean isFinal,
        String payloadJson
) {}