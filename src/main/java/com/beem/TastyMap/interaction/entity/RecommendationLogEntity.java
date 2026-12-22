package com.beem.TastyMap.interaction.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "recommendation_logs",
        indexes = {
                @Index(name = "idx_recommendation_logs_user_created", columnList = "user_id, created_at"),
                @Index(name = "idx_recommendation_logs_request_id", columnList = "request_id")
        }
)
public class RecommendationLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "request_id", nullable = false, unique = true, length = 64)
    private String requestId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "shown_place_ids_json", columnDefinition = "TEXT", nullable = false)
    private String shownPlaceIdsJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public RecommendationLogEntity() {
    }

    public RecommendationLogEntity(String requestId, Long userId, String shownPlaceIdsJson) {
        this.requestId = requestId;
        this.userId = userId;
        this.shownPlaceIdsJson = shownPlaceIdsJson;
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getShownPlaceIdsJson() {
        return shownPlaceIdsJson;
    }

    public void setShownPlaceIdsJson(String shownPlaceIdsJson) {
        this.shownPlaceIdsJson = shownPlaceIdsJson;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
