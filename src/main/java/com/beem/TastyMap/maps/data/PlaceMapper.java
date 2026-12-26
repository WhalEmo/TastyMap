package com.beem.TastyMap.maps.data;

import com.beem.TastyMap.maps.data.geojson.Feature;
import com.beem.TastyMap.maps.data.geojson.FeatureCollection;
import com.beem.TastyMap.maps.data.geojson.Geometry;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

@Component
public class PlaceMapper {

    public FeatureCollection convertToGeoJson(List<PlaceResult> results) {
        FeatureCollection collection = new FeatureCollection();

        for (PlaceResult place : results) {
            Feature feature = new Feature();

            feature.setGeometry(new Geometry(
                    place.getGeometry().getLocation().getLng(),
                    place.getGeometry().getLocation().getLat()
            ));

            feature.addProperty("id", place.getPlace_id());
            feature.addProperty("name", place.getName());
            feature.addProperty("rating", place.getRating());
            feature.addProperty("status", place.getBusiness_status());

            feature.addProperty("category", resolvePrimaryCategory(place.getTypes()));
            feature.addProperty("min_zoom", calculateMinZoom(place));
            feature.addProperty("priority", (place.getRating() != null ? place.getRating() : 0));

            collection.addFeature(feature);
        }
        return collection;
    }

    private int calculateMinZoom(PlaceResult place) {
        double rating = (place.getRating() != null) ? place.getRating() : 0.0;
        int reviewCount = (place.getUser_ratings_total() != null) ? place.getUser_ratings_total() : 0;

        if (rating >= 4.5 || reviewCount > 500) return 10;
        if (rating >= 4.0) return 12;
        if (rating >= 3.0) return 14;
        return 15;
    }

    private String resolvePrimaryCategory(Collection<String> types) {
        if (types == null || types.isEmpty()) {
            return "restaurant";
        }

        Set<String> normalized = types.stream()
                .filter(Objects::nonNull)
                .map(t -> t.trim().toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());

        if (normalized.contains("bakery")) {
            return "bakery";
        }
        if (normalized.contains("cafe")) {
            return "cafe";
        }
        if (normalized.contains("restaurant")
                || normalized.contains("meal_takeaway")
                || normalized.contains("meal_delivery")
                || normalized.contains("food")) {
            return "restaurant";
        }

        return "default";
    }

}
