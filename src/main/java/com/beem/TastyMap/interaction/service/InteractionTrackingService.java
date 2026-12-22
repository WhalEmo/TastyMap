package com.beem.TastyMap.interaction.service;

import com.beem.TastyMap.interaction.dto.TrackInteractionRequest;
import java.util.List;

public interface InteractionTrackingService {

    void trackInteractionAsync(Long userId, TrackInteractionRequest request);

    void trackInteractionsBatchAsync(Long userId, List<TrackInteractionRequest> requests);
}
