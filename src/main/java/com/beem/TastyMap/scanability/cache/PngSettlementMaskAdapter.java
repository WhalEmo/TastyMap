package com.beem.TastyMap.scanability.cache;

import com.beem.TastyMap.scanability.port.SettlementMaskPort;
import java.awt.image.BufferedImage;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Objects;
import javax.imageio.ImageIO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;

public class PngSettlementMaskAdapter implements SettlementMaskPort {

    private static final Logger log = LoggerFactory.getLogger(PngSettlementMaskAdapter.class);

    public static final String DEFAULT_RESOURCE_PATH = "scanability/settlement-mask.png";

    private static final double MIN_LATITUDE = -90.0;
    private static final double MAX_LATITUDE = 90.0;
    private static final double MIN_LONGITUDE = -180.0;
    private static final double MAX_LONGITUDE = 180.0;

    private static final double EARTH_MERIDIONAL_HALF_CIRCUMFERENCE_METERS = 20_003_931.0;
    private static final double EARTH_EQUATORIAL_CIRCUMFERENCE_METERS = 40_075_017.0;
    private static final double MIN_COS_LAT = 0.01;

    private static final int MIN_PIXEL_RADIUS = 1;
    private static final int MAX_PIXEL_RADIUS = 8;

    private final String resourcePath;
    private final int width;
    private final int height;
    private final byte[] intensityPixels;

    public PngSettlementMaskAdapter() {
        this(DEFAULT_RESOURCE_PATH);
    }

    public PngSettlementMaskAdapter(String resourcePath) {
        this.resourcePath = normalizeClasspathPath(resourcePath);

        BufferedImage image = readImageFromClasspath(this.resourcePath);
        int imageWidth = image.getWidth();
        int imageHeight = image.getHeight();
        if (imageWidth <= 0 || imageHeight <= 0) {
            throw new IllegalStateException(
                    "Settlement mask image has invalid dimensions (" + imageWidth + "x" + imageHeight + "): "
                            + this.resourcePath
            );
        }

        int totalPixels;
        try {
            totalPixels = Math.multiplyExact(imageWidth, imageHeight);
        } catch (ArithmeticException ex) {
            throw new IllegalStateException(
                    "Settlement mask image dimensions exceed maximum supported pixel array size ("
                            + imageWidth + "x" + imageHeight + "): " + this.resourcePath,
                    ex
            );
        }

        byte[] pixels = new byte[totalPixels];
        int[] rowBuffer = new int[imageWidth];
        for (int y = 0; y < imageHeight; y++) {
            image.getRGB(0, y, imageWidth, 1, rowBuffer, 0, imageWidth);
            int rowOffset = y * imageWidth;
            for (int x = 0; x < imageWidth; x++) {
                pixels[rowOffset + x] = (byte) extractIntensity(rowBuffer[x]);
            }
        }

        this.width = imageWidth;
        this.height = imageHeight;
        this.intensityPixels = pixels;

        log.info(
                "Loaded PNG settlement mask from classpath '{}' ({}x{}, {} bytes in memory)",
                this.resourcePath,
                this.width,
                this.height,
                this.intensityPixels.length
        );
    }

    PngSettlementMaskAdapter(int width, int height, byte[] intensityPixels) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("width and height must be positive");
        }
        Objects.requireNonNull(intensityPixels, "intensityPixels must not be null");
        if (intensityPixels.length != Math.multiplyExact(width, height)) {
            throw new IllegalArgumentException("intensityPixels length must equal width * height");
        }
        this.resourcePath = "<in-memory>";
        this.width = width;
        this.height = height;
        this.intensityPixels = Arrays.copyOf(intensityPixels, intensityPixels.length);
    }

    @Override
    public double habitationScore(double lat, double lng, Double radiusMeters) {
        if (!isValidCoordinate(lat, lng)) {
            return 0.0;
        }

        int centerX = toPixelX(lng);
        int centerY = toPixelY(lat);

        int radiusY = computePixelRadiusY(radiusMeters);
        int radiusX = computePixelRadiusX(lat, radiusMeters);

        int maxIntensity = 0;
        int minY = Math.max(0, centerY - radiusY);
        int maxY = Math.min(height - 1, centerY + radiusY);

        for (int ny = minY; ny <= maxY; ny++) {
            int rowOffset = ny * width;
            for (int dx = -radiusX; dx <= radiusX; dx++) {
                int nx = Math.floorMod(centerX + dx, width);
                int intensity = intensityPixels[rowOffset + nx] & 0xFF;
                if (intensity > maxIntensity) {
                    maxIntensity = intensity;
                    if (maxIntensity == 255) {
                        return 1.0;
                    }
                }
            }
        }

        return maxIntensity / 255.0;
    }

    public String getResourcePath() {
        return resourcePath;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    private int computePixelRadiusY(Double radiusMeters) {
        if (radiusMeters == null || !Double.isFinite(radiusMeters) || radiusMeters <= 0.0) {
            return MIN_PIXEL_RADIUS;
        }
        double metersPerLatPixel = EARTH_MERIDIONAL_HALF_CIRCUMFERENCE_METERS / height;
        return clampPixelRadius(radiusMeters / metersPerLatPixel);
    }

    private int computePixelRadiusX(double lat, Double radiusMeters) {
        if (radiusMeters == null || !Double.isFinite(radiusMeters) || radiusMeters <= 0.0) {
            return MIN_PIXEL_RADIUS;
        }
        double cosLat = Math.max(Math.abs(Math.cos(Math.toRadians(lat))), MIN_COS_LAT);
        double metersPerLngPixel = (EARTH_EQUATORIAL_CIRCUMFERENCE_METERS * cosLat) / width;
        return clampPixelRadius(radiusMeters / metersPerLngPixel);
    }

    private static int clampPixelRadius(double rawPixels) {
        if (!Double.isFinite(rawPixels) || rawPixels <= MIN_PIXEL_RADIUS) {
            return MIN_PIXEL_RADIUS;
        }
        if (rawPixels >= MAX_PIXEL_RADIUS) {
            return MAX_PIXEL_RADIUS;
        }
        return Math.min(MAX_PIXEL_RADIUS, Math.max(MIN_PIXEL_RADIUS, (int) Math.ceil(rawPixels)));
    }

    private int toPixelX(double lng) {
        double normalizedX = (lng - MIN_LONGITUDE) / 360.0;
        int x = (int) Math.floor(normalizedX * width);
        if (x < 0) {
            return 0;
        }
        if (x >= width) {
            return width - 1;
        }
        return x;
    }

    private int toPixelY(double lat) {
        double normalizedY = (MAX_LATITUDE - lat) / 180.0;
        int y = (int) Math.floor(normalizedY * height);
        if (y < 0) {
            return 0;
        }
        if (y >= height) {
            return height - 1;
        }
        return y;
    }

    private static BufferedImage readImageFromClasspath(String classpathPath) {
        ClassPathResource resource = new ClassPathResource(classpathPath);
        if (!resource.exists()) {
            throw new IllegalStateException(
                    "Settlement mask PNG resource not found on classpath: " + classpathPath
            );
        }

        BufferedImage image;
        try (InputStream rawStream = resource.getInputStream();
             InputStream bufferedStream = new BufferedInputStream(rawStream)) {
            image = ImageIO.read(bufferedStream);
        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Failed to read settlement mask PNG from classpath: " + classpathPath,
                    ex
            );
        }

        if (image == null) {
            throw new IllegalStateException(
                    "Settlement mask resource is empty or not a valid PNG/image format: " + classpathPath
            );
        }

        return image;
    }

    private static int extractIntensity(int argb) {
        int alpha = (argb >>> 24) & 0xFF;
        if (alpha == 0) {
            return 0;
        }
        int red = (argb >>> 16) & 0xFF;
        int green = (argb >>> 8) & 0xFF;
        int blue = argb & 0xFF;
        int luminance = (red * 299 + green * 587 + blue * 114) / 1000;
        return Math.min(255, Math.max(0, luminance));
    }

    private static boolean isValidCoordinate(double lat, double lng) {
        return Double.isFinite(lat)
                && Double.isFinite(lng)
                && lat >= MIN_LATITUDE
                && lat <= MAX_LATITUDE
                && lng >= MIN_LONGITUDE
                && lng <= MAX_LONGITUDE;
    }

    private static String normalizeClasspathPath(String rawPath) {
        if (rawPath == null || rawPath.isBlank()) {
            throw new IllegalArgumentException("resourcePath must not be blank");
        }
        String normalized = rawPath.trim().replace('\\', '/');
        if (normalized.startsWith("classpath:")) {
            normalized = normalized.substring("classpath:".length());
        }
        while (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        if (normalized.isBlank()) {
            throw new IllegalArgumentException("resourcePath must not be blank");
        }
        return normalized;
    }
}
