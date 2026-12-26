package com.beem.TastyMap.mapsReview.entity;

import com.beem.TastyMap.maps.entity.PlaceEntity;
import com.beem.TastyMap.mapsReview.enums.ReviewSource;
import com.beem.TastyMap.mapsReview.enums.ReviewStatus;
import com.beem.TastyMap.mapsReview.enums.ScoreType;
import com.beem.TastyMap.user.account.entity.UserEntity;
import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;


@Entity
@Table(
        name = "place_reviews",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_place_review_time",
                        columnNames = {"place_id", "time"}
                )
        }
)
public class ReviewEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String authorName;
    private Double rating;

    @Column(columnDefinition = "TEXT")
    private String text;

    private Long createdAt;
    private Long updateAt;

    @Column(name = "time")
    private Long time;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReviewSource source;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "place_id", nullable = false)
    private PlaceEntity place;


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private UserEntity user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private ReviewEntity parent;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReviewStatus status;

    private Boolean deleted = false;

    private Integer likeCount = 0;

    @Version
    private Long version;

    @OneToMany(
            mappedBy = "review",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<ScoreEntity> scores = new ArrayList<>();

    @PrePersist
    public void onCreate(){
        if(createdAt == null) createdAt = System.currentTimeMillis();
        if (time == null) time = createdAt / 1000L;
        if(source == null) source = ReviewSource.GOOGLE;
        if(status == null) status = ReviewStatus.APPROVED;
        if(source == ReviewSource.INTERNAL) {
            this.rating = calculateTotalRating();
        }
    }

    @PreUpdate
    public void onUpdate(){
        updateAt = System.currentTimeMillis();
    }

    private double calculateTotalRating(){
        if(scores == null || scores.isEmpty()) return 0;
        return scores.stream()
                .filter(s -> s.getType() == ScoreType.OVERALL)
                .mapToDouble(ScoreEntity::getScore)
                .findFirst()
                .orElseGet(() -> scores.stream()
                        .mapToDouble(ScoreEntity::getScore)
                        .average()
                        .orElse(0.0)
                );
    }


    public ReviewEntity() {
    }

    public ReviewEntity(String authorName, Double rating, String text, Long time, PlaceEntity place) {
        this.authorName = authorName;
        this.rating = rating;
        this.text = text;
        this.time = time;
        this.place = place;
        this.source = ReviewSource.GOOGLE;
        this.status = ReviewStatus.APPROVED;
        this.createdAt = System.currentTimeMillis(); // Bizim DB'ye yazılma anı
    }

    public ReviewEntity(String authorName, String text, ReviewSource source,
                        PlaceEntity place, UserEntity user, ReviewEntity parent, ReviewStatus status
    ) {
        this.authorName = authorName;
        this.text = text;
        this.source = source;
        this.place = place;
        this.user = user;
        this.parent = parent;
        this.status = status;

        long now = System.currentTimeMillis();
        this.createdAt = now;
        this.time = now / 1000L;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getAuthorName() {
        return authorName;
    }

    public void setAuthorName(String authorName) {
        this.authorName = authorName;
    }

    public Double getRating() {
        return rating;
    }

    public void setRating(Double rating) {
        this.rating = rating;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public Long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Long createdAt) {
        this.createdAt = createdAt;
    }

    public PlaceEntity getPlace() {
        return place;
    }

    public void setPlace(PlaceEntity place) {
        this.place = place;
    }


    public Long getUpdateAt() {
        return updateAt;
    }

    public void setUpdateAt(Long updateAt) {
        this.updateAt = updateAt;
    }

    public ReviewSource getSource() {
        return source;
    }

    public void setSource(ReviewSource source) {
        this.source = source;
    }

    public UserEntity getUser() {
        return user;
    }

    public void setUser(UserEntity user) {
        this.user = user;
    }

    public ReviewEntity getParent() {
        return parent;
    }

    public void setParent(ReviewEntity parent) {
        this.parent = parent;
    }

    public ReviewStatus getStatus() {
        return status;
    }

    public void setStatus(ReviewStatus status) {
        this.status = status;
    }

    public Boolean getDeleted() {
        return deleted;
    }

    public void setDeleted(Boolean deleted) {
        this.deleted = deleted;
    }

    public Integer getLikeCount() {
        return likeCount;
    }

    public void setLikeCount(Integer likeCount) {
        this.likeCount = likeCount;
    }

    public List<ScoreEntity> getScores() {
        return scores;
    }

    public void setScores(List<ScoreEntity> scores) {
        this.scores = scores;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public Long getTime() {
        return time;
    }

    public void setTime(Long time) {
        this.time = time;
    }

}