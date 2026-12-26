package com.beem.TastyMap.mapsReview;

import com.beem.TastyMap.ai.event.PlaceReviewsUpdatedEvent;
import com.beem.TastyMap.exceptions.CustomExceptions;
import com.beem.TastyMap.maps.entity.PlaceEntity;
import com.beem.TastyMap.maps.service.PlacesService;
import com.beem.TastyMap.mapsReview.data.ReviewMapper;
import com.beem.TastyMap.mapsReview.data.ReviewResult;
import com.beem.TastyMap.mapsReview.data.ScoreDto;
import com.beem.TastyMap.mapsReview.data.request.SentReviewReq;
import com.beem.TastyMap.mapsReview.data.request.UpdateReviewReq;
import com.beem.TastyMap.mapsReview.data.response.ReviewResponse;
import com.beem.TastyMap.mapsReview.data.ReviewResult;
import com.beem.TastyMap.mapsReview.entity.QReviewEntity;
import com.beem.TastyMap.mapsReview.data.response.UpdatedReviewRes;
import com.beem.TastyMap.mapsReview.entity.ReviewEntity;
import com.beem.TastyMap.mapsReview.entity.ScoreEntity;
import com.beem.TastyMap.mapsReview.enums.ReviewSource;
import com.beem.TastyMap.mapsReview.enums.ReviewStatus;
import com.beem.TastyMap.mapsReview.enums.ScoreType;
import com.beem.TastyMap.mapsReview.repository.ReviewQueryRepository;
import com.beem.TastyMap.mapsReview.repository.ReviewRepo;
import com.beem.TastyMap.rag.event.PlaceReindexEvent;
import com.beem.TastyMap.user.account.entity.UserEntity;
import com.beem.TastyMap.user.account.repo.UserRepo;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import com.beem.TastyMap.redis.RedisKeyGenerator;
import com.beem.TastyMap.user.account.entity.UserEntity;
import com.beem.TastyMap.user.account.repo.UserRepo;
import jakarta.persistence.EntityManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ReviewService {

    private static final Logger log = LoggerFactory.getLogger(ReviewService.class);

    private final ReviewRepo reviewRepo;
    private final PlacesService placesService;
    private final EntityManager entityManager;
    private final UserRepo userRepo;
    private final ReviewMapper reviewMapper;
    private final JPAQueryFactory queryFactory;
    private final ReviewQueryRepository reviewQueryRepository;
    private final MessageSource messageSource;
    private final ApplicationEventPublisher eventPublisher;

    public ReviewService(ReviewRepo reviewRepo,
                         PlacesService placesService,
                         EntityManager entityManager,
                         UserRepo userRepo,
                         ReviewMapper reviewMapper,
                         JPAQueryFactory queryFactory,
                         ReviewQueryRepository reviewQueryRepository,
                         MessageSource messageSource,
                         ApplicationEventPublisher eventPublisher
    ) {
        this.reviewRepo = reviewRepo;
        this.placesService = placesService;
        this.entityManager = entityManager;
        this.userRepo = userRepo;
        this.reviewMapper = reviewMapper;
        this.queryFactory = queryFactory;
        this.reviewQueryRepository = reviewQueryRepository;
        this.messageSource = messageSource;
        this.eventPublisher = eventPublisher;
    }
    private static final int AI_SAMPLE_SIZE = 25;
    private static final long TWO_YEARS_IN_SECONDS = 2L * 365 * 24 * 60 * 60;
    private static final int PREMIUM_LENGTH = 50;
    private static final int FALLBACK_LENGTH = 15;

    public long countValidReviewsForAi(String placeId) {
        long minTimeLimit = 0L;
        return reviewRepo.countByPlace_PlaceIdAndTimeGreaterThanEqual(placeId, minTimeLimit);
    }

    public boolean hasEnoughReviewsForAi(String placeId) {
        return countValidReviewsForAi(placeId) >= 4;
    }

    public List<ReviewEntity> getProportionalReviewsForAi(String placeId) {

        long currentTimeSeconds = System.currentTimeMillis() / 1000;
       // long minTimeLimit = currentTimeSeconds - TWO_YEARS_IN_SECONDS;
        long minTimeLimit = 0L;

        long totalRecentReviews = reviewRepo.countByPlace_PlaceIdAndTimeGreaterThanEqual(placeId, minTimeLimit);
        log.info("AI_DEBUG -> placeId={}, totalRecentReviews={}, minTimeLimit={}", placeId, totalRecentReviews, minTimeLimit);
        /*
        if (totalRecentReviews < 15) {
            return null;
        }

         */
        if (totalRecentReviews < 4) {
            return null;
        }

        long positiveCount = reviewRepo.countByPlace_PlaceIdAndRatingGreaterThanEqualAndTimeGreaterThanEqual(placeId, 4.0, minTimeLimit);
        long neutralCount = reviewRepo.countByPlace_PlaceIdAndRatingBetweenAndTimeGreaterThanEqual(placeId, 3.0, 3.9, minTimeLimit);
        long negativeCount = reviewRepo.countByPlace_PlaceIdAndRatingLessThanAndTimeGreaterThanEqual(placeId, 3.0, minTimeLimit);

        int positiveLimit = (int) Math.round((double) positiveCount / totalRecentReviews * AI_SAMPLE_SIZE);
        int neutralLimit = (int) Math.round((double) neutralCount / totalRecentReviews * AI_SAMPLE_SIZE);
        int negativeLimit = (int) Math.round((double) negativeCount / totalRecentReviews * AI_SAMPLE_SIZE);

        List<ReviewEntity> proportionalSample = new ArrayList<>();

        if (positiveLimit > 0) {
            proportionalSample.addAll(fetchWithFallback(placeId, 4.0, 5.0, minTimeLimit, positiveLimit));
        }
        if (neutralLimit > 0) {
            proportionalSample.addAll(fetchWithFallback(placeId, 3.0, 3.9, minTimeLimit, neutralLimit));
        }
        if (negativeLimit > 0) {
            proportionalSample.addAll(fetchWithFallback(placeId, 1.0, 2.9, minTimeLimit, negativeLimit));
        }
        Collections.shuffle(proportionalSample);
        log.info("AI_DEBUG -> placeId={}, total={}, pos={}, neu={}, neg={}, secilenYorumSayisi={}",
                placeId, totalRecentReviews, positiveCount, neutralCount, negativeCount, proportionalSample.size());
        return proportionalSample;
    }

    private List<ReviewEntity> fetchWithFallback(String placeId, Double minRating, Double maxRating, Long minTimeLimit, int quota) {
        if (quota <= 0) return new ArrayList<>();

        List<ReviewEntity> reviews = new ArrayList<>(reviewRepo.findQualityReviewsByRatingRangeAndTime(
                placeId, minRating, maxRating, minTimeLimit, PREMIUM_LENGTH, PageRequest.of(0, quota)));

        if (reviews.size() == quota) {
            return reviews;
        }

        int missingCount = quota - reviews.size();

        List<ReviewEntity> fallbackReviews = reviewRepo.findFallbackReviews(
                placeId, minRating, maxRating, minTimeLimit,
                FALLBACK_LENGTH, PREMIUM_LENGTH,
                PageRequest.of(0, missingCount)
        );

        reviews.addAll(fallbackReviews);
        return reviews;
    }

    private String getMessage(String code) {
        return messageSource.getMessage(code, null, LocaleContextHolder.getLocale());
    }

    @Transactional
    public ReviewResponse getPlaceReviews(String placeId, int page, int size) {
        return getReviewDataBaseToResponse(
                placeId,
                page,
                size
        );
    }

    private ReviewResponse getReviewDataBaseToResponse(String placeId, int page, int size){
        List<ReviewResult> reviewResults = reviewQueryRepository
                .findReviews(placeId, page, size);

        return new ReviewResponse(
                page,
                size,
                reviewResults,
                placeId
        );
    }

    private ReviewEntity getParentReviewReference(Long parentId) {
        if (parentId == null) {
            return null;
        }
        if (!reviewRepo.existsById(parentId)) {
            throw new CustomExceptions.NotFoundException(getMessage("review.parent.not.found"));
        }
        return entityManager.getReference(ReviewEntity.class, parentId);
    }

    private ReviewEntity getReviewEntity(Long id) {
        return reviewRepo
                .findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, getMessage("review.not.found")));
    }

    private ReviewEntity getReviewByUserIdAndReviewId(Long userId, Long reviewId) {
        return reviewRepo
                .findByIdAndUserId(reviewId, userId)
                .orElseThrow(() -> new CustomExceptions.NotFoundException(getMessage("review.user.not.found")));
    }

    @Transactional
    public ReviewResult sendPlaceReview(SentReviewReq request, Long userId){
        if (request.getMainRating() == null || request.getMainRating() < 0.5 || request.getMainRating() > 5.0) {
            throw new CustomExceptions.ServiceException("Rating must be between 0.5 and 5.0");
        }

        if (request.getParentId() == null) {
            boolean alreadyReviewed = reviewRepo.existsByPlace_PlaceIdAndUserIdAndParentIsNullAndStatus(
                    request.getPlaceId(),
                    userId,
                    ReviewStatus.APPROVED
            );
            if (alreadyReviewed) {
                throw new CustomExceptions.InvalidException("Bu mekana zaten bir değerlendirme yaptınız. Mevcut yorumunuzu güncelleyebilirsiniz.");
            }
        }

        PlaceEntity place = placesService.getReferenceIfExists(request.getPlaceId());

        createReviewRequestDtoControl(request, place.getId());

        UserEntity user = userRepo.findById(userId)
                .orElseThrow(() -> new CustomExceptions.NotFoundException(getMessage("review.user.entity.not.found")));

        ReviewEntity entity = new ReviewEntity(
                user.getUsername(),
                request.getContent(),
                ReviewSource.INTERNAL,
                place,
                user,
                this.getParentReviewReference(
                        request.getParentId()
                ),
                ReviewStatus.APPROVED
        );

        entity.setRating(request.getMainRating());

        List<ScoreDto> scoreDto = applyScoreListCreate(request, entity);

        reviewRepo.saveAndFlush(entity);

        if (request.getParentId() == null) {
            updateTastyMapPlaceStats(place.getId());

            if (request.getContent() != null && request.getContent().trim().length() >= 25) {
                eventPublisher.publishEvent(new PlaceReindexEvent(place.getId(), "USER_REVIEW_ADDED"));
            }
            if (request.getContent() != null && !request.getContent().trim().isEmpty()) {
                eventPublisher.publishEvent(new PlaceReviewsUpdatedEvent(request.getPlaceId()));
            }
        }

        return new ReviewResult(
                entity.getId(),
                user.getId(),
                user.getUsername(),
                user.getProfile(),
                entity.getRating(),
                entity.getText(),
                entity.getSource(),
                entity.getParent() != null ? entity.getParent().getId() : null,
                entity.getLikeCount(),
                entity.getTime(),
                entity.getCreatedAt(),
                entity.getUpdateAt(),
                scoreDto
        );
    }


    @Transactional
    public Map<String, Object> deletePlaceReview(Long reviewId, Long userId) {
        ReviewEntity review = getReviewByUserIdAndReviewId(userId, reviewId);
        if (review.getStatus() != ReviewStatus.APPROVED) {
            throw new CustomExceptions.InvalidException(getMessage("review.not.approved"));
        }
        review.setStatus(ReviewStatus.REJECTED);

        reviewRepo.rejectChildReviews(reviewId, ReviewStatus.REJECTED);
        reviewRepo.saveAndFlush(review);

        if (review.getPlace() != null && review.getParent() == null) {
            updateTastyMapPlaceStats(review.getPlace().getId());
            eventPublisher.publishEvent(new PlaceReviewsUpdatedEvent(review.getPlace().getPlaceId()));
        }

        return reviewMapper.toDeletedReviewRes();
    }

    @Transactional
    public ReviewResult patchPlaceReview(UpdateReviewReq request, Long userId){
        ReviewEntity review =
                getReviewByUserIdAndReviewId(userId, request.getReviewId());

        //Security
        if(review.getStatus() != ReviewStatus.APPROVED)
            throw new CustomExceptions.ServiceException(getMessage("review.not.approved"));

        if (request.getMainRating() == null || request.getMainRating() < 0.5 || request.getMainRating() > 5.0) {
            throw new CustomExceptions.ServiceException("Rating must be between 0.5 and 5.0");
        }
        updateScoreRatingControl(request);
        updateChildParentScoreControl(review, request);


        review.setRating(request.getMainRating());
        review.setText(request.getContent() != null ? request.getContent().trim() : null);
        review.setUpdateAt(System.currentTimeMillis());

        //Apply
        applyScoreUpdates(review, request);
        applyScoreDelete(review, request);

        ReviewEntity updatedReview = reviewRepo.saveAndFlush(review);

        if (review.getPlace() != null) {
            updateTastyMapPlaceStats(review.getPlace().getId());
            if (review.getParent() == null) {
                eventPublisher.publishEvent(new PlaceReviewsUpdatedEvent(review.getPlace().getPlaceId()));
            }
        }

        List<ScoreDto> currentScoreDtos = updatedReview.getScores() != null
                ? updatedReview.getScores().stream()
                .map(s -> new ScoreDto(s.getType(), s.getScore()))
                .toList()
                : List.of();

        UserEntity user = updatedReview.getUser();

        return new ReviewResult(
                updatedReview.getId(),
                user != null ? user.getId() : null,
                updatedReview.getAuthorName(),
                user != null ? user.getProfile() : null,
                updatedReview.getRating(),
                updatedReview.getText(),
                updatedReview.getSource(),
                updatedReview.getParent() != null ? updatedReview.getParent().getId() : null,
                updatedReview.getLikeCount(),
                updatedReview.getTime(),
                updatedReview.getCreatedAt(),
                updatedReview.getUpdateAt(),
                currentScoreDtos
        );
    }

    private void applyScoreUpdates(ReviewEntity review, UpdateReviewReq request) {
        if (request.getScores() == null) return;
        Map<ScoreType, ScoreEntity> existing =
                review.getScores().stream()
                        .collect(Collectors.toMap(
                                ScoreEntity::getType,
                                Function.identity()
                        ));

        for (ScoreDto sr : request.getScores()) {
            ScoreEntity score = existing.get(sr.getType());

            if (score != null) {
                score.setScore(sr.getScore());
            } else {
                review.getScores().add(new ScoreEntity(
                        sr.getType(),
                        sr.getScore(),
                        review
                ));
            }
        }

        ScoreEntity overAll = existing.get(ScoreType.OVERALL);

        if (overAll != null) {
            overAll.setScore(request.getMainRating());
        } else {
            review.getScores().add(
                    new ScoreEntity(
                            ScoreType.OVERALL,
                            request.getMainRating(),
                            review
                    )
            );
        }
    }

    private void applyScoreDelete(ReviewEntity review, UpdateReviewReq request) {
        if (request.getScores() == null) return;
        Set<ScoreType> incomingTypes =
                request.getScores().stream()
                        .map(ScoreDto::getType)
                        .collect(Collectors.toSet());

        review.getScores().removeIf(
                score -> score.getType() != ScoreType.OVERALL && !incomingTypes.contains(score.getType())
        );
    }

    private void updateScoreRatingControl(UpdateReviewReq req){
        if(req.getScores() == null) return;
        for(ScoreDto score: req.getScores()){
            if(score.getScore()<=0 || score.getScore()>5) throw new CustomExceptions.ServiceException(getMessage("review.score.out.of.bounds"));
        }
    }

    private void updateChildParentScoreControl(ReviewEntity entity, UpdateReviewReq request) {
        boolean isChildReview = entity.getParent() != null;
        boolean hasScores = request.getScores() != null && !request.getScores().isEmpty();

        if (isChildReview && hasScores) {
            throw new CustomExceptions.ServiceException(getMessage("review.child.cannot.have.scores"));
        }
    }

    private void updateTastyMapPlaceStats(Long placeId) {
        QReviewEntity review = QReviewEntity.reviewEntity;

        NumberExpression<Double> avgScoreExpr = review.rating.avg();
        NumberExpression<Long> countExpr = review.count();

        Tuple stats = queryFactory
                .select(avgScoreExpr, countExpr)
                .from(review)
                .where(
                        review.place.id.eq(placeId),
                        review.source.eq(ReviewSource.INTERNAL),
                        review.parent.isNull(),
                        review.status.eq(ReviewStatus.APPROVED),
                        review.deleted.isFalse()
                )
                .fetchOne();

        Double avgScore = stats != null ? stats.get(avgScoreExpr) : null;
        Long reviewCount = stats != null ? stats.get(countExpr) : 0L;

        double calculatedRating = (avgScore != null) ? Math.round(avgScore * 10.0) / 10.0 : 0.0;
        int calculatedCount = (reviewCount != null) ? reviewCount.intValue() : 0;

        PlaceEntity place = placesService.findById(placeId);
        place.setTastyMapRating(calculatedRating);
        place.setTastyMapReviewCount(calculatedCount);

        placesService.save(place);
        placesService.evictPlaceCache(place.getPlaceId());
    }

    private void createReviewRequestDtoControl(SentReviewReq request, Long placeId){
        if(request.getParentId() != null){
            if(
                    !reviewRepo.existsByIdAndPlaceIdAndSourceAndStatus(request.getParentId(),
                            placeId,
                            ReviewSource.INTERNAL,
                            ReviewStatus.APPROVED
                    )
            ){
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        getMessage("review.parent.must.be.approved")
                );
            }
            if (request.getScores() != null) {
                throw new CustomExceptions.ServiceException(getMessage("review.child.cannot.have.scores"));
            }
        }
    }

    private List<ScoreDto> applyScoreListCreate(SentReviewReq request, ReviewEntity entity){

        boolean isChildReview = request.getParentId() != null;
        boolean hasScores = request.getScores() != null && !request.getScores().isEmpty();

        if (isChildReview && hasScores) {
            throw new CustomExceptions.ServiceException(getMessage("review.child.cannot.have.scores"));
        }


        List<ScoreEntity> scoreEntities = new ArrayList<>();

        if (!isChildReview && request.getMainRating() != null) {
            scoreEntities.add(new ScoreEntity(ScoreType.OVERALL, request.getMainRating(), entity));
        }

        if (hasScores) {
            for (ScoreDto scoreDto : request.getScores()) {
                if (scoreDto.getType() != ScoreType.OVERALL) {
                    scoreEntities.add(new ScoreEntity(scoreDto.getType(), scoreDto.getScore(), entity));
                }
            }
        }

        entity.setScores(scoreEntities);

        return scoreEntities.stream()
                .map(scoreEntity -> {
                    return new ScoreDto(
                            scoreEntity.getType(),
                            scoreEntity.getScore()
                    );
                }).toList();
    }
}