package com.beem.TastyMap.interaction.entity;

import com.beem.TastyMap.interaction.model.InteractionEventType;
import com.beem.TastyMap.interaction.model.InteractionSource;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "user_interactions",
        indexes = {
                @Index(name = "idx_user_interactions_user_created", columnList = "user_id, created_at"),
                @Index(name = "idx_user_interactions_request_id", columnList = "request_id"),
                @Index(name = "idx_user_interactions_place_event", columnList = "place_id, event_type")
        }
)
public class UserInteractionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "place_id", nullable = false, length = 128)
    private String placeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 32)
    private InteractionEventType eventType;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 32)
    private InteractionSource source;

    @Column(name = "request_id", nullable = true, length = 64)
    private String requestId;

    @Column(name = "distance_km", nullable = true)
    private Double distanceKm;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public UserInteractionEntity() {
    }

    public UserInteractionEntity(
            Long userId,
            String placeId,
            InteractionEventType eventType,
            InteractionSource source,
            String requestId,
            Double distanceKm
    ) {
        this.userId = userId;
        this.placeId = placeId;
        this.eventType = eventType;
        this.source = source;
        this.requestId = requestId;
        this.distanceKm = distanceKm;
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

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getPlaceId() {
        return placeId;
    }

    public void setPlaceId(String placeId) {
        this.placeId = placeId;
    }

    public InteractionEventType getEventType() {
        return eventType;
    }

    public void setEventType(InteractionEventType eventType) {
        this.eventType = eventType;
    }

    public InteractionSource getSource() {
        return source;
    }

    public void setSource(InteractionSource source) {
        this.source = source;
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public Double getDistanceKm() {
        return distanceKm;
    }

    public void setDistanceKm(Double distanceKm) {
        this.distanceKm = distanceKm;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
