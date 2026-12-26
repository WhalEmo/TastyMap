package com.beem.TastyMap.ai.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "place_ai_summaries")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class PlaceAiSummaryEntity {

    @Id
    @Column(name = "place_id", nullable = false, updatable = false)
    private String placeId;

    @Column(name = "summary_text", columnDefinition = "TEXT", nullable = false)
    private String summaryText;

    @Column(name = "review_count_at_generation", nullable = false)
    private long reviewCountAtGeneration;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}