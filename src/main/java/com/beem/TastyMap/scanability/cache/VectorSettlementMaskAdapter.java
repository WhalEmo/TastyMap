package com.beem.TastyMap.scanability.cache;

import com.beem.TastyMap.scanability.port.SettlementMaskPort;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;

public class VectorSettlementMaskAdapter implements SettlementMaskPort {

    private static final Logger log = LoggerFactory.getLogger(VectorSettlementMaskAdapter.class);

    public static final String DEFAULT_URBAN_POLYGONS_RESOURCE_PATH = "scanability/urban-polygons.bin";
    public static final String DEFAULT_SETTLEMENTS_RESOURCE_PATH = "scanability/settlements.bin";

    private static final int URBAN_MAGIC = 0x544D5550; // "TMUP"
    private static final int SETTLEMENTS_MAGIC = 0x544D5354; // "TMST"
    private static final int FORMAT_VERSION = 1;
    private static final int MAX_POLYGON_COUNT = 2_000_000;
    private static final int MAX_VERTICES_PER_POLYGON = 1_000_000;
    private static final int MAX_SETTLEMENT_COUNT = 10_000_000;

    private static final double MIN_LATITUDE = -90.0;
    private static final double MAX_LATITUDE = 90.0;
    private static final double MIN_LONGITUDE = -180.0;
    private static final double MAX_LONGITUDE = 180.0;

    private static final double CELL_SIZE_DEGREES = 0.5;
    private static final int LAT_CELLS = 360; // 180 / 0.5
    private static final int LNG_CELLS = 720; // 360 / 0.5
    private static final int CELL_KEY_LNG_BITS = 10; // 2^10 = 1024 > 720

    private static final double DEFAULT_SCAN_RADIUS_KM = 1.0;
    private static final double FRINGE_BUFFER_KM = 1.5;
    private static final double EARTH_RADIUS_KM = 6_371.0088;
    private static final double KM_PER_DEGREE_LAT = 111.32;
    private static final double MAX_NEIGHBOR_LAT_DELTA_DEGREES = CELL_SIZE_DEGREES * 2.0;

    private static final double SCORE_URBAN_POLYGON = 1.0;
    private static final double SCORE_SETTLEMENT_CORE = 0.85;
    private static final double SCORE_SETTLEMENT_FRINGE = 0.25;
    private static final double SCORE_UNINHABITED = 0.0;

    private final String urbanPolygonsResourcePath;
    private final String settlementsResourcePath;

    private final UrbanPolygon[] urbanPolygons;
    private final Map<Integer, int[]> polygonGrid;

    private final float[] settlementLats;
    private final float[] settlementLngs;
    private final float[] settlementRadiiKm;
    private final Map<Integer, int[]> settlementGrid;

    public VectorSettlementMaskAdapter() {
        this(DEFAULT_URBAN_POLYGONS_RESOURCE_PATH, DEFAULT_SETTLEMENTS_RESOURCE_PATH);
    }

    public VectorSettlementMaskAdapter(String urbanPolygonsResourcePath, String settlementsResourcePath) {
        this.urbanPolygonsResourcePath = normalizeClasspathPath(
                urbanPolygonsResourcePath,
                "urbanPolygonsResourcePath"
        );
        this.settlementsResourcePath = normalizeClasspathPath(
                settlementsResourcePath,
                "settlementsResourcePath"
        );

        this.urbanPolygons = loadUrbanPolygons(this.urbanPolygonsResourcePath);
        this.polygonGrid = buildPolygonGrid(this.urbanPolygons);

        SettlementData settlementData = loadSettlements(this.settlementsResourcePath);
        this.settlementLats = settlementData.lats();
        this.settlementLngs = settlementData.lngs();
        this.settlementRadiiKm = settlementData.radiiKm();
        this.settlementGrid = buildSettlementGrid(this.settlementLats, this.settlementLngs);

        log.info(
                "Loaded vector settlement mask: {} urban polygons ({} grid cells) from '{}', "
                        + "{} settlements ({} grid cells) from '{}'",
                this.urbanPolygons.length,
                this.polygonGrid.size(),
                this.urbanPolygonsResourcePath,
                this.settlementLats.length,
                this.settlementGrid.size(),
                this.settlementsResourcePath
        );
    }

    @Override
    public double habitationScore(double lat, double lng, Double radiusMeters) {
        if (!isValidCoordinate(lat, lng)) {
            return SCORE_UNINHABITED;
        }

        int centerLatCell = toLatCell(lat);
        int centerLngCell = toLngCell(lng);

        if (isInsideAnyUrbanPolygon(lat, lng, centerLatCell, centerLngCell)) {
            return SCORE_URBAN_POLYGON;
        }

        double scanRadiusKm = resolveScanRadiusKm(radiusMeters);
        return evaluateNearestSettlement(lat, lng, centerLatCell, centerLngCell, scanRadiusKm);
    }

    public String getUrbanPolygonsResourcePath() {
        return urbanPolygonsResourcePath;
    }

    public String getSettlementsResourcePath() {
        return settlementsResourcePath;
    }

    public int getUrbanPolygonCount() {
        return urbanPolygons.length;
    }

    public int getSettlementCount() {
        return settlementLats.length;
    }

    private boolean isInsideAnyUrbanPolygon(double lat, double lng, int centerLatCell, int centerLngCell) {
        if (checkPolygonBucket(lat, lng, centerLatCell, centerLngCell)) {
            return true;
        }

        for (int dy = -1; dy <= 1; dy++) {
            int latCell = centerLatCell + dy;
            if (latCell < 0 || latCell >= LAT_CELLS) {
                continue;
            }
            for (int dx = -1; dx <= 1; dx++) {
                if (dx == 0 && dy == 0) {
                    continue;
                }
                int lngCell = Math.floorMod(centerLngCell + dx, LNG_CELLS);
                if (checkPolygonBucket(lat, lng, latCell, lngCell)) {
                    return true;
                }
            }
        }

        return false;
    }

    private boolean checkPolygonBucket(double lat, double lng, int latCell, int lngCell) {
        int[] indices = polygonGrid.get(packCellKey(latCell, lngCell));
        if (indices == null) {
            return false;
        }
        for (int idx : indices) {
            if (urbanPolygons[idx].contains(lat, lng)) {
                return true;
            }
        }
        return false;
    }

    private double evaluateNearestSettlement(
            double lat,
            double lng,
            int centerLatCell,
            int centerLngCell,
            double scanRadiusKm
    ) {
        double bestScore = SCORE_UNINHABITED;
        double cosQueryLat = Math.cos(Math.toRadians(lat));
        double maxNeighborAbsLat = Math.min(MAX_LATITUDE, Math.abs(lat) + MAX_NEIGHBOR_LAT_DELTA_DEGREES);
        double minKmPerDegreeLng = KM_PER_DEGREE_LAT * Math.max(0.0, Math.cos(Math.toRadians(maxNeighborAbsLat)));

        for (int dy = -1; dy <= 1; dy++) {
            int latCell = centerLatCell + dy;
            if (latCell < 0 || latCell >= LAT_CELLS) {
                continue;
            }
            for (int dx = -1; dx <= 1; dx++) {
                int lngCell = Math.floorMod(centerLngCell + dx, LNG_CELLS);
                int[] indices = settlementGrid.get(packCellKey(latCell, lngCell));
                if (indices == null) {
                    continue;
                }

                for (int idx : indices) {
                    double sLat = settlementLats[idx];
                    double sLng = settlementLngs[idx];
                    double coreLimitKm = settlementRadiiKm[idx] + scanRadiusKm;
                    double fringeLimitKm = coreLimitKm + FRINGE_BUFFER_KM;

                    if (Math.abs(lat - sLat) * KM_PER_DEGREE_LAT > fringeLimitKm) {
                        continue;
                    }

                    if (minKmPerDegreeLng > 0.0) {
                        double dLng = Math.abs(lng - sLng);
                        if (dLng > 180.0) {
                            dLng = 360.0 - dLng;
                        }
                        if (dLng * minKmPerDegreeLng > fringeLimitKm) {
                            continue;
                        }
                    }

                    double distanceKm = haversineKm(lat, lng, cosQueryLat, sLat, sLng);
                    if (distanceKm <= coreLimitKm) {
                        return SCORE_SETTLEMENT_CORE;
                    }
                    if (distanceKm <= fringeLimitKm) {
                        bestScore = SCORE_SETTLEMENT_FRINGE;
                    }
                }
            }
        }

        return bestScore;
    }

    private static UrbanPolygon[] loadUrbanPolygons(String classpathPath) {
        ClassPathResource resource = requireClasspathResource(classpathPath, "Urban polygons");
        try (InputStream rawStream = resource.getInputStream();
             DataInputStream in = new DataInputStream(new BufferedInputStream(rawStream, 65_536))) {
            int magic = in.readInt();
            if (magic != URBAN_MAGIC) {
                throw new IllegalStateException(
                        "Invalid magic header in urban polygons binary: " + classpathPath
                );
            }
            int version = in.readInt();
            if (version != FORMAT_VERSION) {
                throw new IllegalStateException(
                        "Unsupported urban polygons binary version " + version + ": " + classpathPath
                );
            }
            int polygonCount = in.readInt();
            if (polygonCount < 0 || polygonCount > MAX_POLYGON_COUNT) {
                throw new IllegalStateException(
                        "Invalid polygon count (" + polygonCount + ") in: " + classpathPath
                );
            }

            UrbanPolygon[] polygons = new UrbanPolygon[polygonCount];
            for (int i = 0; i < polygonCount; i++) {
                float minLat = in.readFloat();
                float maxLat = in.readFloat();
                float minLng = in.readFloat();
                float maxLng = in.readFloat();
                if (!isValidCoordinate(minLat, minLng)
                        || !isValidCoordinate(maxLat, maxLng)
                        || minLat > maxLat
                        || minLng > maxLng) {
                    throw new IllegalStateException(
                            "Invalid polygon bounding box at index " + i + " in: " + classpathPath
                    );
                }

                int vertexCount = in.readInt();
                if (vertexCount < 3 || vertexCount > MAX_VERTICES_PER_POLYGON) {
                    throw new IllegalStateException(
                            "Invalid polygon vertex count (" + vertexCount + ") at index " + i + " in: " + classpathPath
                    );
                }

                float[] lats = new float[vertexCount];
                float[] lngs = new float[vertexCount];
                for (int v = 0; v < vertexCount; v++) {
                    float vLat = in.readFloat();
                    float vLng = in.readFloat();
                    if (!isValidCoordinate(vLat, vLng)) {
                        throw new IllegalStateException(
                                "Invalid polygon vertex at polygon=" + i + ", vertex=" + v + " in: " + classpathPath
                        );
                    }
                    lats[v] = vLat;
                    lngs[v] = vLng;
                }
                polygons[i] = new UrbanPolygon(minLat, maxLat, minLng, maxLng, lats, lngs);
            }
            return polygons;
        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Failed to read urban polygons binary from classpath: " + classpathPath,
                    ex
            );
        }
    }

    private static SettlementData loadSettlements(String classpathPath) {
        ClassPathResource resource = requireClasspathResource(classpathPath, "Settlements");
        try (InputStream rawStream = resource.getInputStream();
             DataInputStream in = new DataInputStream(new BufferedInputStream(rawStream, 65_536))) {
            int magic = in.readInt();
            if (magic != SETTLEMENTS_MAGIC) {
                throw new IllegalStateException(
                        "Invalid magic header in settlements binary: " + classpathPath
                );
            }
            int version = in.readInt();
            if (version != FORMAT_VERSION) {
                throw new IllegalStateException(
                        "Unsupported settlements binary version " + version + ": " + classpathPath
                );
            }
            int recordCount = in.readInt();
            if (recordCount < 0 || recordCount > MAX_SETTLEMENT_COUNT) {
                throw new IllegalStateException(
                        "Invalid settlement record count (" + recordCount + ") in: " + classpathPath
                );
            }

            float[] lats = new float[recordCount];
            float[] lngs = new float[recordCount];
            float[] radiiKm = new float[recordCount];
            for (int i = 0; i < recordCount; i++) {
                float lat = in.readFloat();
                float lng = in.readFloat();
                float radiusKm = in.readFloat();
                if (!isValidCoordinate(lat, lng) || !Float.isFinite(radiusKm) || radiusKm < 0.0f) {
                    throw new IllegalStateException(
                            "Invalid settlement entry at index " + i + " in: " + classpathPath
                    );
                }
                lats[i] = lat;
                lngs[i] = lng;
                radiiKm[i] = radiusKm;
            }
            return new SettlementData(lats, lngs, radiiKm);
        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Failed to read settlements binary from classpath: " + classpathPath,
                    ex
            );
        }
    }

    private static Map<Integer, int[]> buildPolygonGrid(UrbanPolygon[] polygons) {
        Map<Integer, List<Integer>> temp = new HashMap<>();
        for (int i = 0; i < polygons.length; i++) {
            UrbanPolygon p = polygons[i];
            int minLatCell = toLatCell(p.minLat());
            int maxLatCell = toLatCell(p.maxLat());
            int minLngCell = toLngCell(p.minLng());
            int maxLngCell = toLngCell(p.maxLng());

            for (int latCell = minLatCell; latCell <= maxLatCell; latCell++) {
                for (int lngCell = minLngCell; lngCell <= maxLngCell; lngCell++) {
                    int key = packCellKey(latCell, lngCell);
                    temp.computeIfAbsent(key, ignored -> new ArrayList<>(4)).add(i);
                }
            }
        }
        return compactBuckets(temp);
    }

    private static Map<Integer, int[]> buildSettlementGrid(float[] lats, float[] lngs) {
        Map<Integer, List<Integer>> temp = new HashMap<>();
        for (int i = 0; i < lats.length; i++) {
            int key = packCellKey(toLatCell(lats[i]), toLngCell(lngs[i]));
            temp.computeIfAbsent(key, ignored -> new ArrayList<>(8)).add(i);
        }
        return compactBuckets(temp);
    }

    private static Map<Integer, int[]> compactBuckets(Map<Integer, List<Integer>> source) {
        Map<Integer, int[]> compacted = new HashMap<>(Math.max(16, (int) (source.size() / 0.75f) + 1));
        for (Map.Entry<Integer, List<Integer>> entry : source.entrySet()) {
            List<Integer> list = entry.getValue();
            int[] arr = new int[list.size()];
            for (int i = 0; i < list.size(); i++) {
                arr[i] = list.get(i);
            }
            compacted.put(entry.getKey(), arr);
        }
        return compacted;
    }

    private static double resolveScanRadiusKm(Double radiusMeters) {
        if (radiusMeters == null || !Double.isFinite(radiusMeters) || radiusMeters <= 0.0) {
            return DEFAULT_SCAN_RADIUS_KM;
        }
        return radiusMeters / 1000.0;
    }

    private static double haversineKm(
            double lat1,
            double lng1,
            double cosLat1,
            double lat2,
            double lng2
    ) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double sinHalfLat = Math.sin(dLat * 0.5);
        double sinHalfLng = Math.sin(dLng * 0.5);
        double a = (sinHalfLat * sinHalfLat)
                + cosLat1
                * Math.cos(Math.toRadians(lat2))
                * (sinHalfLng * sinHalfLng);
        double clamped = Math.min(1.0, Math.max(0.0, a));
        return 2.0 * EARTH_RADIUS_KM * Math.asin(Math.sqrt(clamped));
    }

    private static int toLatCell(double lat) {
        int cell = (int) Math.floor((lat - MIN_LATITUDE) / CELL_SIZE_DEGREES);
        if (cell < 0) {
            return 0;
        }
        if (cell >= LAT_CELLS) {
            return LAT_CELLS - 1;
        }
        return cell;
    }

    private static int toLngCell(double lng) {
        int cell = (int) Math.floor((lng - MIN_LONGITUDE) / CELL_SIZE_DEGREES);
        if (cell < 0) {
            return 0;
        }
        if (cell >= LNG_CELLS) {
            return LNG_CELLS - 1;
        }
        return cell;
    }

    private static int packCellKey(int latCell, int lngCell) {
        return (latCell << CELL_KEY_LNG_BITS) | lngCell;
    }

    private static ClassPathResource requireClasspathResource(String classpathPath, String label) {
        ClassPathResource resource = new ClassPathResource(classpathPath);
        if (!resource.exists()) {
            throw new IllegalStateException(
                    label + " binary resource not found on classpath: " + classpathPath
            );
        }
        return resource;
    }

    private static boolean isValidCoordinate(double lat, double lng) {
        return Double.isFinite(lat)
                && Double.isFinite(lng)
                && lat >= MIN_LATITUDE
                && lat <= MAX_LATITUDE
                && lng >= MIN_LONGITUDE
                && lng <= MAX_LONGITUDE;
    }

    private static String normalizeClasspathPath(String rawPath, String paramName) {
        if (rawPath == null || rawPath.isBlank()) {
            throw new IllegalArgumentException(paramName + " must not be blank");
        }
        String normalized = rawPath.trim().replace('\\', '/');
        if (normalized.startsWith("classpath:")) {
            normalized = normalized.substring("classpath:".length());
        }
        while (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        if (normalized.isBlank()) {
            throw new IllegalArgumentException(paramName + " must not be blank");
        }
        return normalized;
    }

    private record SettlementData(float[] lats, float[] lngs, float[] radiiKm) {
    }

    private static final class UrbanPolygon {

        private final float minLat;
        private final float maxLat;
        private final float minLng;
        private final float maxLng;
        private final float[] lats;
        private final float[] lngs;

        private UrbanPolygon(
                float minLat,
                float maxLat,
                float minLng,
                float maxLng,
                float[] lats,
                float[] lngs
        ) {
            this.minLat = minLat;
            this.maxLat = maxLat;
            this.minLng = minLng;
            this.maxLng = maxLng;
            this.lats = Objects.requireNonNull(lats, "lats must not be null");
            this.lngs = Objects.requireNonNull(lngs, "lngs must not be null");
        }

        private float minLat() {
            return minLat;
        }

        private float maxLat() {
            return maxLat;
        }

        private float minLng() {
            return minLng;
        }

        private float maxLng() {
            return maxLng;
        }

        private boolean contains(double lat, double lng) {
            if (lat < minLat || lat > maxLat || lng < minLng || lng > maxLng) {
                return false;
            }

            boolean inside = false;
            int n = lats.length;
            for (int i = 0, j = n - 1; i < n; j = i++) {
                double yi = lats[i];
                double xi = lngs[i];
                double yj = lats[j];
                double xj = lngs[j];

                if ((yi > lat) != (yj > lat)) {
                    double intersectLng = xi + ((lat - yi) * (xj - xi)) / (yj - yi);
                    if (lng < intersectLng) {
                        inside = !inside;
                    }
                }
            }
            return inside;
        }
    }
}
