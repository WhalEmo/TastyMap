package com.beem.TastyMap.ai.event;

import com.beem.TastyMap.ai.AiOrchestratorService;
import com.beem.TastyMap.mapsReview.ReviewService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class AiSummaryEventListener {
    private final AiOrchestratorService orchestratorService;
    private final ReviewService reviewService;

    public AiSummaryEventListener(AiOrchestratorService orchestratorService, ReviewService reviewService) {
        this.orchestratorService = orchestratorService;
        this.reviewService = reviewService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onReviewsUpdated(PlaceReviewsUpdatedEvent event) {
        String placeId = event.placeId();
        long currentCount = reviewService.countValidReviewsForAi(placeId);

        if (currentCount < 4) {
            orchestratorService.deleteSummary(placeId);
            return;
        }

        if (orchestratorService.isSummaryStaleOrMissing(placeId, currentCount)) {
            orchestratorService.triggerGenerationIfNotLocked(placeId);
        }
    }
}
