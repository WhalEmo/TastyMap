package com.beem.TastyMap.search;


import com.beem.TastyMap.maps.entity.PlaceEntity;
import com.beem.TastyMap.user.account.entity.UserEntity;
import com.beem.TastyMap.search.data.AppUserResult;
import com.beem.TastyMap.search.data.GlobalSearchResult;
import com.beem.TastyMap.search.data.SearchMapper;
import com.beem.TastyMap.search.data.VenueResult;
import jakarta.persistence.EntityManager;
import org.hibernate.search.engine.search.query.SearchResult;
import org.hibernate.search.engine.spatial.DistanceUnit;
import org.hibernate.search.engine.spatial.GeoPoint;
import org.hibernate.search.mapper.orm.Search;
import org.hibernate.search.mapper.orm.session.SearchSession;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Collections;
import java.util.Locale;

@Service
public class GlobalSearchService {

    private final EntityManager manager;
    private final SearchMapper mapper;

    public GlobalSearchService(EntityManager manager, SearchMapper mapper) {
        this.manager = manager;
        this.mapper = mapper;
    }

    public GlobalSearchResult searchEverything(
            String searchText,
            Double userLat,
            Double userLng,
            int page,
            int size
    ){
        SearchSession searchSession = Search.session(manager);

        String queryText = searchText == null ? "" : searchText.trim();
        if (queryText.isEmpty()) {
            return mapper.toGlobalSearchResult(Collections.emptyList());
        }

        int offSet = page * size;

        SearchResult<Object> results = searchSession.search(Arrays.asList(PlaceEntity.class, UserEntity.class))
                .select(f -> f.<Object>composite(
                        projection -> {
                            String username = (String) projection.get(2);

                            if (username != null) {
                                return new AppUserResult(
                                        (Long) projection.get(0),
                                        username,
                                        (String) projection.get(3),
                                        (String) projection.get(5)
                                );
                            } else {
                                return new VenueResult(
                                        (Long) projection.get(0),
                                        (String) projection.get(6),
                                        (String) projection.get(1),
                                        (String) projection.get(4),
                                        (Double) projection.get(7),
                                        (Double) projection.get(8),
                                        (Double) projection.get(9),
                                        (Double) projection.get(10)
                                );
                            }
                        },
                        f.field("id", Long.class),              // 0
                        f.field("name", String.class),          // 1
                        f.field("username", String.class),      // 2
                        f.field("biography", String.class),     // 3
                        f.field("vicinity", String.class),      // 4
                        f.field("profile", String.class),       // 5
                        f.field("placeId", String.class),       // 6
                        f.field("latitude", Double.class),      // 7
                        f.field("longitude", Double.class),     // 8
                        f.field("googleRating", Double.class),  // 9
                        f.field("tastyMapRating", Double.class) // 10
                ))
                .where(f -> {
                    var root = f.bool()
                            .must(f.bool()
                                    .should(f.match()
                                            .field("placeSearchName").boost(3.0f)
                                            .field("types").boost(1.8f)
                                            .matching(queryText)
                                    )
                                    .should(f.match()
                                            .fields("name", "vicinity", "username", "surname")
                                            .matching(queryText)
                                            .fuzzy(1)
                                    )
                                    .should(f.wildcard()
                                            .fields("name", "username")
                                            .matching(queryText.toLowerCase(java.util.Locale.ROOT) + "*")
                                    )
                            );
                    if (userLat != null && userLng != null) {
                        GeoPoint userLocation = GeoPoint.of(userLat, userLng);

                        root.should(f.spatial().within()
                                .field("location").boost(3.0f)
                                .circle(userLocation, 1.0, DistanceUnit.KILOMETERS));

                        root.should(f.spatial().within()
                                .field("location").boost(1.8f)
                                .circle(userLocation, 5.0, DistanceUnit.KILOMETERS));

                        root.should(f.spatial().within()
                                .field("location").boost(0.8f)
                                .circle(userLocation, 15.0, DistanceUnit.KILOMETERS));
                    }
                    return root;
                })
                .fetch(
                        offSet,
                        size
                );

        return mapper.toGlobalSearchResult(results.hits());
    }
}
