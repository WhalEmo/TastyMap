package com.beem.TastyMap.interaction.service;

import com.beem.TastyMap.interaction.config.InteractionAsyncConfig;
import com.beem.TastyMap.interaction.entity.RecommendationLogEntity;
import com.beem.TastyMap.interaction.port.RecommendationLogPort;
import com.beem.TastyMap.interaction.repository.RecommendationLogRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class RecommendationLogServiceImpl implements RecommendationLogPort {

    private static final Logger log = LoggerFactory.getLogger(RecommendationLogServiceImpl.class);
    private static final int MAX_REQUEST_ID_LENGTH = 64;

    private final RecommendationLogRepository recommendationLogRepository;
    private final ObjectMapper objectMapper;

    public RecommendationLogServiceImpl(
            RecommendationLogRepository recommendationLogRepository,
            ObjectMapper objectMapper
    ) {
        this.recommendationLogRepository = recommendationLogRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    @Async(InteractionAsyncConfig.INTERACTION_TASK_EXECUTOR)
    public void logShownRecommendationsAsync(String requestId, Long userId, List<String> placeIds) {
        if (requestId == null || requestId.isBlank() || userId == null || placeIds == null || placeIds.isEmpty()) {
            log.warn(
                    "Skipping recommendation log due to invalid arguments (requestId={}, userId={}, placeCount={})",
                    requestId,
                    userId,
                    placeIds == null ? 0 : placeIds.size()
            );
            return;
        }

        String normalizedRequestId = requestId.trim();
        if (normalizedRequestId.length() > MAX_REQUEST_ID_LENGTH) {
            log.warn(
                    "Skipping recommendation log because requestId exceeds {} characters (userId={}, length={})",
                    MAX_REQUEST_ID_LENGTH,
                    userId,
                    normalizedRequestId.length()
            );
            return;
        }

        List<String> sanitizedPlaceIds = sanitizePlaceIds(placeIds);
        if (sanitizedPlaceIds.isEmpty()) {
            log.warn(
                    "Skipping recommendation log because no valid placeIds remained (requestId={}, userId={})",
                    normalizedRequestId,
                    userId
            );
            return;
        }

        try {
            String shownPlaceIdsJson = objectMapper.writeValueAsString(sanitizedPlaceIds);
            RecommendationLogEntity entity = new RecommendationLogEntity(
                    normalizedRequestId,
                    userId,
                    shownPlaceIdsJson
            );
            recommendationLogRepository.save(entity);
        } catch (JsonProcessingException ex) {
            log.error(
                    "Failed to serialize shown placeIds to JSON (requestId={}, userId={}, placeCount={})",
                    normalizedRequestId,
                    userId,
                    sanitizedPlaceIds.size(),
                    ex
            );
        } catch (DataIntegrityViolationException ex) {
            log.warn(
                    "Could not persist recommendation log due to constraint violation (requestId={}, userId={}): {}",
                    normalizedRequestId,
                    userId,
                    ex.getMostSpecificCause().getMessage()
            );
        } catch (Exception ex) {
            log.error(
                    "Failed to persist recommendation log (requestId={}, userId={})",
                    normalizedRequestId,
                    userId,
                    ex
            );
        }
    }

    private List<String> sanitizePlaceIds(List<String> placeIds) {
        List<String> sanitized = new ArrayList<>(placeIds.size());
        for (String placeId : placeIds) {
            if (placeId != null) {
                String trimmed = placeId.trim();
                if (!trimmed.isEmpty()) {
                    sanitized.add(trimmed);
                }
            }
        }
        return sanitized;
    }
}
