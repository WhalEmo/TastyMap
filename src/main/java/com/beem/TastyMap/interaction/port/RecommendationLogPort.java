package com.beem.TastyMap.interaction.port;

import java.util.List;

public interface RecommendationLogPort {
    void logShownRecommendationsAsync(String requestId, Long userId, List<String> placeIds);
}