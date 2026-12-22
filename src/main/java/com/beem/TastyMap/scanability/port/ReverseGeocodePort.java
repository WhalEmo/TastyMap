package com.beem.TastyMap.scanability.port;

import com.beem.TastyMap.scanability.model.GeocodeSummary;
import java.util.Optional;

public interface ReverseGeocodePort {

    Optional<GeocodeSummary> reverseGeocode(double lat, double lng);
}
