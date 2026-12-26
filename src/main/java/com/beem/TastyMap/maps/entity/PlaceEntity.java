package com.beem.TastyMap.maps.entity;

import com.beem.TastyMap.maps.data.PlaceDetailsResult;
import com.beem.TastyMap.maps.data.PlaceResult;
import com.beem.TastyMap.maps.data.google.GooglePlaceDetailsDto;
import com.beem.TastyMap.maps.service.PlaceCategoryFilter;
import com.beem.TastyMap.mapsReview.entity.ReviewEntity;
import jakarta.persistence.*;
import org.hibernate.search.engine.backend.types.Projectable;
import org.hibernate.search.mapper.pojo.bridge.builtin.annotation.GeoPointBinding;
import org.hibernate.search.mapper.pojo.bridge.builtin.annotation.Latitude;
import org.hibernate.search.mapper.pojo.bridge.builtin.annotation.Longitude;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.DocumentId;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.FullTextField;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.GenericField;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.Indexed;

import java.time.LocalDateTime;
import java.util.*;

@Indexed
@GeoPointBinding(fieldName = "location")
@Entity
@Table(name = "places")
public class PlaceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @DocumentId
    @GenericField(projectable = Projectable.YES)
    private Long id;

    @GenericField(projectable = Projectable.YES)
    @Column(name = "place_id", nullable = false, unique = true)
    private String placeId;

    @FullTextField(projectable = Projectable.YES)
    @FullTextField(
            name = "placeSearchName",
            analyzer = "tasty_index",
            searchAnalyzer = "tasty_search"
    )
    @Column(nullable = false)
    private String name;

    @FullTextField(projectable = Projectable.YES)
    private String vicinity;

    @GenericField(projectable = Projectable.YES)
    @Column(name = "google_rating")
    private Double googleRating = 0.0;

    @Column(name = "google_review_count")
    private Integer googleReviewCount = 0;

    @GenericField(projectable = Projectable.YES)
    @Column(name = "tastymap_rating")
    private Double tastyMapRating = 0.0;

    @Column(name = "tastymap_review_count")
    private Integer tastyMapReviewCount = 0;

    private Integer priceLevel;

    private String businessStatus;

    private String formattedPhoneNumber;
    private String internationalPhoneNumber;
    private String website;

    @Embedded
    private OpeningHoursEmbeddable openingHours;

    @Embedded
    private PlaceAddressEmbeddable address;

    @OneToMany(
            mappedBy = "place",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<ReviewEntity> reviews = new ArrayList<>();

    @Latitude
    @GenericField(projectable = Projectable.YES)
    private Double latitude;

    @Longitude
    @GenericField(projectable = Projectable.YES)
    private Double longitude;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "grid_id", nullable = false)
    private GridEntity grid;

    @FullTextField(
            analyzer = "tasty_index",
            searchAnalyzer = "tasty_search"
    )
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "place_types",
            joinColumns = @JoinColumn(name = "place_id")
    )
    @Column(name = "type")
    private Set<String> types = new HashSet<>();

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private LocalDateTime lastSyncedAt;

    private String formattedAddress;

    @Column(name = "last_indexed_review_count", nullable = false)
    private Integer lastIndexedReviewCount = 0;

    @Column(name = "last_indexed_reviews_hash", columnDefinition = "CHAR(64)")
    private String lastIndexedReviewsHash;


    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    public void onUpdate() {
        updatedAt = LocalDateTime.now();
    }


    public static PlaceEntity fromDto(PlaceResult dto) {
        PlaceEntity entity = new PlaceEntity();

        if(dto.getId() != null) entity.setId(dto.getId());

        entity.setPlaceId(dto.getPlace_id());
        entity.setName(dto.getName());
        entity.setVicinity(dto.getVicinity());
        entity.setGoogleRating(dto.getRating());
        entity.setPriceLevel(dto.getPrice_level());
        entity.setGoogleReviewCount(dto.getUser_ratings_total());
        entity.setBusinessStatus(dto.getBusiness_status());

        if (dto.getGeometry() != null) {
            entity.setLatitude(dto.getGeometry().getLocation().getLat());
            entity.setLongitude(dto.getGeometry().getLocation().getLng());
        }


        entity.setTypes(dto.getTypes());
        return entity;
    }

    public static PlaceEntity fromDetailsDto(GooglePlaceDetailsDto dto){
        PlaceEntity entity = new PlaceEntity();

        entity.setPlaceId(dto.getPlace_id());
        entity.setName(dto.getName());

        entity.setGoogleRating(dto.getRating() != null ? dto.getRating() : 0.0);
        entity.setGoogleReviewCount(dto.getUserRatingsTotal() != null ? dto.getUserRatingsTotal() : 0);

        entity.setPriceLevel(dto.getPriceLevel());

        if (dto.getGeometry() != null) {
            entity.setLatitude(dto.getGeometry().getLocation().getLat());
            entity.setLongitude(dto.getGeometry().getLocation().getLng());
        }

        entity.setTypes(dto.getTypes());

        entity.setFormattedPhoneNumber(dto.getFormattedPhoneNumber());
        entity.setInternationalPhoneNumber(dto.getInternationalPhoneNumber());
        entity.setWebsite(dto.getWebsite());


        if (dto.getOpeningHours() != null) {
            entity.setOpeningHours(new OpeningHoursEmbeddable(
                    dto.getOpeningHours().getOpen_now(),
                    dto.getOpeningHours().getWeekday_text()
            ));
        }

        entity.setFormattedAddress(dto.getFormattedAddress());
        entity.setAddress(PlaceAddressEmbeddable.fromAddressComponents(dto.getAddressComponents()));

        return entity;
    }

    public void updateFromDetailsDto(GooglePlaceDetailsDto dto) {
        this.setName(dto.getName());
        this.setGoogleRating(dto.getRating() != null ? dto.getRating() : 0);
        this.setPriceLevel(dto.getPriceLevel());
        this.setGoogleReviewCount(dto.getUserRatingsTotal() != null ? dto.getUserRatingsTotal() : 0);

        if (dto.getGeometry() != null) {
            this.setLatitude(dto.getGeometry().getLocation().getLat());
            this.setLongitude(dto.getGeometry().getLocation().getLng());
        }

        if (dto.getTypes() != null) {
            this.setTypes(dto.getTypes());
        }

        this.setFormattedPhoneNumber(dto.getFormattedPhoneNumber());
        this.setInternationalPhoneNumber(dto.getInternationalPhoneNumber());
        this.setWebsite(dto.getWebsite());
        this.setFormattedAddress(dto.getFormattedAddress());

        if (dto.getAddressComponents() != null && !dto.getAddressComponents().isEmpty()) {
            this.setAddress(PlaceAddressEmbeddable.fromAddressComponents(dto.getAddressComponents()));
        }

        if (dto.getOpeningHours() != null) {
            this.setOpeningHours(new OpeningHoursEmbeddable(
                    dto.getOpeningHours().getOpen_now(),
                    dto.getOpeningHours().getWeekday_text()
            ));
        }

        this.lastSyncedAt = LocalDateTime.now();
    }




    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Set<String> getTypes() {
        return types;
    }

    public void setTypes(Collection<String> rawTypes) {
        this.types.clear();
        if (rawTypes != null) {
            this.types.addAll(PlaceCategoryFilter.filterTypes(new ArrayList<>(rawTypes)));
        }
    }



    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPlaceId() {
        return placeId;
    }

    public void setPlaceId(String placeId) {
        this.placeId = placeId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getVicinity() {
        return vicinity;
    }

    public void setVicinity(String vicinity) {
        this.vicinity = vicinity;
    }

    public Integer getPriceLevel() {
        return priceLevel;
    }

    public void setPriceLevel(Integer priceLevel) {
        this.priceLevel = priceLevel;
    }

    public String getBusinessStatus() {
        return businessStatus;
    }

    public void setBusinessStatus(String businessStatus) {
        this.businessStatus = businessStatus;
    }

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    public GridEntity getGrid() {
        return grid;
    }

    public void setGrid(GridEntity grid) {
        this.grid = grid;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getFormattedPhoneNumber() {
        return formattedPhoneNumber;
    }

    public void setFormattedPhoneNumber(String formattedPhoneNumber) {
        this.formattedPhoneNumber = formattedPhoneNumber;
    }

    public String getInternationalPhoneNumber() {
        return internationalPhoneNumber;
    }

    public void setInternationalPhoneNumber(String internationalPhoneNumber) {
        this.internationalPhoneNumber = internationalPhoneNumber;
    }

    public String getWebsite() {
        return website;
    }

    public void setWebsite(String website) {
        this.website = website;
    }

    public OpeningHoursEmbeddable getOpeningHours() {
        return openingHours;
    }

    public void setOpeningHours(OpeningHoursEmbeddable openingHours) {
        if (Objects.equals(this.openingHours, openingHours)) {
            return;
        }
        this.openingHours = openingHours;
    }

    public List<ReviewEntity> getReviews() {
        return reviews;
    }


    public String getFormattedAddress() {
        return formattedAddress;
    }

    public void setFormattedAddress(String formattedAddress) {
        this.formattedAddress = formattedAddress;
    }

    public void setReviews(List<ReviewEntity> reviews) {
        this.reviews = reviews;
    }

    public Double getGoogleRating() {
        return googleRating;
    }

    public void setGoogleRating(Double googleRating) {
        this.googleRating = googleRating;
    }

    public Integer getGoogleReviewCount() {
        return googleReviewCount;
    }

    public void setGoogleReviewCount(Integer googleReviewCount) {
        this.googleReviewCount = googleReviewCount;
    }

    public Double getTastyMapRating() {
        return tastyMapRating;
    }

    public void setTastyMapRating(Double tastymapRating) {
        this.tastyMapRating = tastymapRating;
    }

    public Integer getTastyMapReviewCount() {
        return tastyMapReviewCount;
    }

    public void setTastyMapReviewCount(Integer tastymapReviewCount) {
        this.tastyMapReviewCount = tastymapReviewCount;
    }

    public LocalDateTime getLastSyncedAt() {
        return lastSyncedAt;
    }

    public void setLastSyncedAt(LocalDateTime lastSyncedAt) {
        this.lastSyncedAt = lastSyncedAt;
    }

    public PlaceAddressEmbeddable getAddress() {
        return address;
    }

    public void setAddress(PlaceAddressEmbeddable address) {
        if (Objects.equals(this.address, address)) {
            return;
        }
        this.address = address;
    }

    public Integer getLastIndexedReviewCount() {
        return lastIndexedReviewCount;
    }

    public void setLastIndexedReviewCount(Integer lastIndexedReviewCount) {
        this.lastIndexedReviewCount = lastIndexedReviewCount;
    }

    public String getLastIndexedReviewsHash() {
        return lastIndexedReviewsHash;
    }

    public void setLastIndexedReviewsHash(String lastIndexedReviewsHash) {
        this.lastIndexedReviewsHash = lastIndexedReviewsHash;
    }
}
