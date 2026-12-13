package com.beem.TastyMap.maps.service; // veya maps.util

import java.util.*;
import java.util.stream.Collectors;

public final class PlaceCategoryFilter {

    private static final Set<String> IGNORED_TYPES = Set.of(
            "establishment",
            "point_of_interest",
            "premise",
            "subpremise",
            "geocode",
            "political",
            "locality",
            "route",
            "street_address",
            "plus_code"
    );

    private PlaceCategoryFilter() {}

    public static List<String> filterTypes(List<String> rawTypes) {
        if (rawTypes == null || rawTypes.isEmpty()) {
            return Collections.emptyList();
        }

        return rawTypes.stream()
                .filter(Objects::nonNull)
                .map(type -> type.trim().toLowerCase(Locale.ROOT))
                .filter(type -> !type.isEmpty() && !IGNORED_TYPES.contains(type))
                .distinct()
                .collect(Collectors.toCollection(ArrayList::new));
    }
}