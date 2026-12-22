package com.beem.TastyMap.visit.dto;

import com.beem.TastyMap.visit.entity.VisitEntity;

import java.time.LocalDateTime;

public class VisitResponseDTO {
    private Long visitId;
    private LocalDateTime createdAt;

    private String placeId;
    private String placeName;
    private String categories;
    private String city;
    private String district;
    private String neighbourhood;
    private String formattedAddress;
    private double latitude;
    private double longitude;
    private Double tastyMapRating;
    private Double googleRating;

    public VisitResponseDTO(
            Long visitId,
            LocalDateTime createdAt,
            String placeId,
            String placeName,
            String categories,
            String city,
            String district,
            String neighbourhood,
            String formattedAddress,
            double latitude,
            double longitude,
            Double tastyMapRating,
            Double googleRating
    ) {
        this.visitId = visitId;
        this.createdAt = createdAt;
        this.placeId = placeId;
        this.placeName = placeName;
        this.categories = categories;
        this.city = city;
        this.district = district;
        this.neighbourhood = neighbourhood;
        this.formattedAddress = formattedAddress;
        this.latitude = latitude;
        this.longitude = longitude;
        this.tastyMapRating = tastyMapRating;
        this.googleRating = googleRating;
    }

    public VisitResponseDTO(VisitEntity entity) {
        this.visitId = entity.getId();
        this.createdAt = entity.getCreatedAt();
        this.placeId = entity.getPlaceEmbedded().getPlaceId();
        this.placeName = entity.getPlaceEmbedded().getPlaceName();
        this.categories = entity.getPlaceEmbedded().getCategories();
        this.city = entity.getPlaceEmbedded().getCity();
        this.district = entity.getPlaceEmbedded().getDistrict();
        this.neighbourhood = entity.getPlaceEmbedded().getNeighbourhood();
        this.formattedAddress = entity.getPlaceEmbedded().getFormattedAddress();
        this.latitude = entity.getPlaceEmbedded().getLatitude();
        this.longitude = entity.getPlaceEmbedded().getLongitude();
        this.tastyMapRating = entity.getPlaceEmbedded().getTastyMapRating();
        this.googleRating = entity.getPlaceEmbedded().getGoogleRating();
    }

    public Long getVisitId() {
        return visitId;
    }

    public void setVisitId(Long visitId) {
        this.visitId = visitId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getPlaceId() {
        return placeId;
    }

    public void setPlaceId(String placeId) {
        this.placeId = placeId;
    }

    public String getPlaceName() {
        return placeName;
    }

    public void setPlaceName(String placeName) {
        this.placeName = placeName;
    }

    public String getCategories() {
        return categories;
    }

    public void setCategories(String categories) {
        this.categories = categories;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getDistrict() {
        return district;
    }

    public void setDistrict(String district) {
        this.district = district;
    }

    public String getNeighbourhood() {
        return neighbourhood;
    }

    public void setNeighbourhood(String neighbourhood) {
        this.neighbourhood = neighbourhood;
    }

    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    public Double getTastyMapRating() {
        return tastyMapRating;
    }

    public void setTastyMapRating(Double tastyMapRating) {
        this.tastyMapRating = tastyMapRating;
    }

    public Double getGoogleRating() {
        return googleRating;
    }

    public void setGoogleRating(Double googleRating) {
        this.googleRating = googleRating;
    }

    public String getFormattedAddress() {
        return formattedAddress;
    }

    public void setFormattedAddress(String formattedAddress) {
        this.formattedAddress = formattedAddress;
    }
}
