package com.beem.TastyMap.rag.data.dto;


public record PlaceReindexCheckDTO(
        Long placeDbId,
        String formattedAddress,
        Integer googleReviewCount,
        Integer tastyMapReviewCount,
        Integer lastIndexedReviewCount,
        String lastIndexedReviewsHash
) {}