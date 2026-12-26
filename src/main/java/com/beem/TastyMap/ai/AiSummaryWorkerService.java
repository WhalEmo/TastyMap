package com.beem.TastyMap.ai;

import com.beem.TastyMap.ai.entity.PlaceAiSummaryEntity;
import com.beem.TastyMap.ai.repository.PlaceAiSummaryRepository;
import com.beem.TastyMap.mapsReview.ReviewService;
import com.beem.TastyMap.mapsReview.entity.ReviewEntity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
@Slf4j
@Service
public class AiSummaryWorkerService {
    private final ReviewService reviewService;
    private final AiSummaryService aiSummaryService;
    private final PlaceAiSummaryRepository placeAiSummaryRepository;
    private final StringRedisTemplate stringRedisTemplate;

    public static final String CACHE_PREFIX = "ai_summary:";
    public static final String LOCK_PREFIX = "ai_lock:";
    private static final Duration CACHE_TTL = Duration.ofHours(24);

    public AiSummaryWorkerService(ReviewService reviewService, AiSummaryService aiSummaryService, PlaceAiSummaryRepository placeAiSummaryRepository, StringRedisTemplate stringRedisTemplate) {
        this.reviewService = reviewService;
        this.aiSummaryService = aiSummaryService;
        this.placeAiSummaryRepository = placeAiSummaryRepository;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    @Async("aiExecutor")
    public void generateAndSaveAsync(String placeId) {
        String lockKey = LOCK_PREFIX + placeId;
        try {
            long currentReviewCount = reviewService.countValidReviewsForAi(placeId);
            List<ReviewEntity> reviews = reviewService.getProportionalReviewsForAi(placeId);
            if (reviews == null || reviews.isEmpty()) {
                return;
            }

            AiSummaryResponse result = aiSummaryService.getRestaurantSummary(reviews);
            if (result.status() == AiSummaryStatus.READY && result.summaryText() != null) {
                PlaceAiSummaryEntity entity = PlaceAiSummaryEntity.builder()
                        .placeId(placeId)
                        .summaryText(result.summaryText())
                        .reviewCountAtGeneration(currentReviewCount)
                        .updatedAt(Instant.now())
                        .build();
                placeAiSummaryRepository.save(entity);

                stringRedisTemplate.opsForValue().set(CACHE_PREFIX + placeId, result.summaryText(), CACHE_TTL);
                log.info("AI özeti güncellendi: placeId={}, reviewCount={}", placeId, currentReviewCount);
            }
        } catch (Exception e) {
            log.error("AI özet worker hatası (placeId={}): {}", placeId, e.getMessage(), e);
        } finally {
            stringRedisTemplate.delete(lockKey);
        }
    }
}






















