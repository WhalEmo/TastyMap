package com.beem.TastyMap.interaction.service;

import com.beem.TastyMap.interaction.config.InteractionAsyncConfig;
import com.beem.TastyMap.interaction.dto.TrackInteractionRequest;
import com.beem.TastyMap.interaction.entity.UserInteractionEntity;
import com.beem.TastyMap.interaction.repository.UserInteractionRepository;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class InteractionTrackingServiceImpl implements InteractionTrackingService {

    private static final Logger log = LoggerFactory.getLogger(InteractionTrackingServiceImpl.class);

    private final UserInteractionRepository userInteractionRepository;

    public InteractionTrackingServiceImpl(UserInteractionRepository userInteractionRepository) {
        this.userInteractionRepository = userInteractionRepository;
    }

    @Override
    @Async(InteractionAsyncConfig.INTERACTION_TASK_EXECUTOR)
    public void trackInteractionAsync(Long userId, TrackInteractionRequest request) {
        if (userId == null || request == null) {
            log.warn("Skipping interaction tracking due to missing userId or request payload");
            return;
        }

        try {
            UserInteractionEntity entity = toEntity(userId, request);
            userInteractionRepository.save(entity);
        } catch (Exception ex) {
            log.error(
                    "Failed to persist user interaction (userId={}, placeId={}, eventType={}, requestId={})",
                    userId,
                    request.placeId(),
                    request.eventType(),
                    request.requestId(),
                    ex
            );
        }
    }

    @Override
    @Async(InteractionAsyncConfig.INTERACTION_TASK_EXECUTOR)
    public void trackInteractionsBatchAsync(Long userId, List<TrackInteractionRequest> requests) {
        if (userId == null || requests == null || requests.isEmpty()) {
            log.warn("Skipping batch interaction tracking due to missing userId or empty event list");
            return;
        }

        try {
            List<UserInteractionEntity> entities = new ArrayList<>(requests.size());
            for (TrackInteractionRequest request : requests) {
                if (request != null) {
                    entities.add(toEntity(userId, request));
                }
            }

            if (entities.isEmpty()) {
                return;
            }

            userInteractionRepository.saveAll(entities);
        } catch (Exception ex) {
            log.error(
                    "Failed to persist batch user interactions (userId={}, batchSize={})",
                    userId,
                    requests.size(),
                    ex
            );
        }
    }

    private UserInteractionEntity toEntity(Long userId, TrackInteractionRequest request) {
        return new UserInteractionEntity(
                userId,
                request.placeId().trim(),
                request.eventType(),
                request.source(),
                normalizeNullable(request.requestId()),
                request.distanceKm()
        );
    }

    private String normalizeNullable(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
