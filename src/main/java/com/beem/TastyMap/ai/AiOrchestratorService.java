package com.beem.TastyMap.ai;

import com.beem.TastyMap.ai.entity.PlaceAiSummaryEntity;
import com.beem.TastyMap.ai.repository.PlaceAiSummaryRepository;
import com.beem.TastyMap.mapsReview.ReviewService;
import com.beem.TastyMap.mapsReview.entity.ReviewEntity;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static com.beem.TastyMap.ai.AiSummaryWorkerService.CACHE_PREFIX;
import static com.beem.TastyMap.ai.AiSummaryWorkerService.LOCK_PREFIX;

@Service
public class AiOrchestratorService {
    private final StringRedisTemplate redisTemplate;
    private final PlaceAiSummaryRepository summaryRepository;
    private final ReviewService reviewService;
    private final AiSummaryWorkerService workerService;

    private static final Duration LOCK_TTL = Duration.ofSeconds(90);
    private static final Duration CACHE_TTL = Duration.ofHours(24);

    public AiOrchestratorService(StringRedisTemplate redisTemplate, PlaceAiSummaryRepository summaryRepository, ReviewService reviewService, AiSummaryWorkerService workerService) {
        this.redisTemplate = redisTemplate;
        this.summaryRepository = summaryRepository;
        this.reviewService = reviewService;
        this.workerService = workerService;
    }
    private static final long REFRESH_REVIEW_DELTA = 5L;

    public boolean isSummaryStaleOrMissing(String placeId, long currentReviewCount) {
        Optional<PlaceAiSummaryEntity> existing = summaryRepository.findById(placeId);
        if (existing.isEmpty()) {
            return true;
        }

        long diff = Math.abs(currentReviewCount - existing.get().getReviewCountAtGeneration());
        return diff >= REFRESH_REVIEW_DELTA;
    }

    public AiSummaryResponse getOrTriggerAiSummary(String placeId) {
        String cached = redisTemplate.opsForValue().get(CACHE_PREFIX + placeId);
        if (cached != null) {
            return AiSummaryResponse.ready(cached);
        }
        if (redisTemplate.hasKey(LOCK_PREFIX + placeId)) {
            return AiSummaryResponse.processing();
        }
        Optional<PlaceAiSummaryEntity> dbSummary = summaryRepository.findById(placeId);
        if (dbSummary.isPresent()){
            String text = dbSummary.get().getSummaryText();
            redisTemplate.opsForValue().set(CACHE_PREFIX + placeId, text, CACHE_TTL);
            return AiSummaryResponse.ready(text);
        }
        if (!reviewService.hasEnoughReviewsForAi(placeId)) {
            return AiSummaryResponse.insufficientData();
        }

        triggerGenerationIfNotLocked(placeId);

        return AiSummaryResponse.processing();
    }
    public void triggerGenerationIfNotLocked(String placeId) {
        String lockKey = LOCK_PREFIX + placeId;
        Boolean lockAcquired = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", LOCK_TTL);

        if (Boolean.TRUE.equals(lockAcquired)) {
            workerService.generateAndSaveAsync(placeId);
        }
    }
    public void deleteSummary(String placeId) {
        summaryRepository.deleteById(placeId);
        redisTemplate.delete(CACHE_PREFIX + placeId);
    }
}
