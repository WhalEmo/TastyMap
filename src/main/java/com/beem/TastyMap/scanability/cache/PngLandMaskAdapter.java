package com.beem.TastyMap.scanability.cache;

import com.beem.TastyMap.scanability.port.LandMaskPort;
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

public class PngLandMaskAdapter implements LandMaskPort {

    private static final Logger log = LoggerFactory.getLogger(PngLandMaskAdapter.class);

    public static final String DEFAULT_RESOURCE_PATH = "scanability/land-mask.png";
    public static final int DEFAULT_LAND_BRIGHTNESS_THRESHOLD = 128;

    private static final double MIN_LATITUDE = -90.0;
    private static final double MAX_LATITUDE = 90.0;
    private static final double MIN_LONGITUDE = -180.0;
    private static final double MAX_LONGITUDE = 180.0;

    private final String resourcePath;
    private final int width;
    private final int height;
    private final boolean[] landPixels;
    private final boolean coastalToleranceEnabled;

    public PngLandMaskAdapter() {
        this(DEFAULT_RESOURCE_PATH, true, DEFAULT_LAND_BRIGHTNESS_THRESHOLD);
    }

    public PngLandMaskAdapter(String resourcePath, boolean coastalToleranceEnabled) {
        this(resourcePath, coastalToleranceEnabled, DEFAULT_LAND_BRIGHTNESS_THRESHOLD);
    }

    public PngLandMaskAdapter(
            String resourcePath,
            boolean coastalToleranceEnabled,
            int landBrightnessThreshold
    ) {
        if (landBrightnessThreshold < 0 || landBrightnessThreshold > 255) {
            throw new IllegalArgumentException("landBrightnessThreshold must be between 0 and 255");
        }

        this.resourcePath = normalizeClasspathPath(resourcePath);
        this.coastalToleranceEnabled = coastalToleranceEnabled;

        BufferedImage image = readImageFromClasspath(this.resourcePath);
        int imageWidth = image.getWidth();
        int imageHeight = image.getHeight();
        if (imageWidth <= 0 || imageHeight <= 0) {
            throw new IllegalStateException(
                    "Land mask image has invalid dimensions (" + imageWidth + "x" + imageHeight + "): "
                            + this.resourcePath
            );
        }

        int totalPixels;
        try {
            totalPixels = Math.multiplyExact(imageWidth, imageHeight);
        } catch (ArithmeticException ex) {
            throw new IllegalStateException(
                    "Land mask image dimensions exceed maximum supported pixel array size ("
                            + imageWidth + "x" + imageHeight + "): " + this.resourcePath,
                    ex
            );
        }

        boolean[] pixels = new boolean[totalPixels];
        int[] rowBuffer = new int[imageWidth];
        for (int y = 0; y < imageHeight; y++) {
            image.getRGB(0, y, imageWidth, 1, rowBuffer, 0, imageWidth);
            int rowOffset = y * imageWidth;
            for (int x = 0; x < imageWidth; x++) {
                pixels[rowOffset + x] = isLandPixel(rowBuffer[x], landBrightnessThreshold);
            }
        }

        this.width = imageWidth;
        this.height = imageHeight;
        this.landPixels = pixels;

        log.info(
                "Loaded PNG land mask from classpath '{}' ({}x{}, coastalToleranceEnabled={}, brightnessThreshold={})",
                this.resourcePath,
                this.width,
                this.height,
                this.coastalToleranceEnabled,
                landBrightnessThreshold
        );
    }

    PngLandMaskAdapter(int width, int height, boolean[] landPixels, boolean coastalToleranceEnabled) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("width and height must be positive");
        }
        Objects.requireNonNull(landPixels, "landPixels must not be null");
        if (landPixels.length != Math.multiplyExact(width, height)) {
            throw new IllegalArgumentException("landPixels length must equal width * height");
        }
        this.resourcePath = "<in-memory>";
        this.width = width;
        this.height = height;
        this.landPixels = Arrays.copyOf(landPixels, landPixels.length);
        this.coastalToleranceEnabled = coastalToleranceEnabled;
    }

    @Override
    public boolean isLand(double lat, double lng) {
        if (!isValidCoordinate(lat, lng)) {
            return false;
        }

        int centerX = toPixelX(lng);
        int centerY = toPixelY(lat);

        if (landPixels[(centerY * width) + centerX]) {
            return true;
        }

        if (!coastalToleranceEnabled) {
            return false;
        }

        for (int dy = -1; dy <= 1; dy++) {
            int ny = centerY + dy;
            if (ny < 0 || ny >= height) {
                continue;
            }
            int rowOffset = ny * width;
            for (int dx = -1; dx <= 1; dx++) {
                if (dx == 0 && dy == 0) {
                    continue;
                }
                int nx = Math.floorMod(centerX + dx, width);
                if (landPixels[rowOffset + nx]) {
                    return true;
                }
            }
        }

        return false;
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

    public boolean isCoastalToleranceEnabled() {
        return coastalToleranceEnabled;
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
                    "Land mask PNG resource not found on classpath: " + classpathPath
            );
        }

        BufferedImage image;
        try (InputStream rawStream = resource.getInputStream();
             InputStream bufferedStream = new BufferedInputStream(rawStream)) {
            image = ImageIO.read(bufferedStream);
        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Failed to read land mask PNG from classpath: " + classpathPath,
                    ex
            );
        }

        if (image == null) {
            throw new IllegalStateException(
                    "Land mask resource is empty or not a valid PNG/image format: " + classpathPath
            );
        }

        return image;
    }

    private static boolean isLandPixel(int argb, int threshold) {
        int alpha = (argb >>> 24) & 0xFF;
        if (alpha == 0) {
            return false;
        }
        int red = (argb >>> 16) & 0xFF;
        int green = (argb >>> 8) & 0xFF;
        int blue = argb & 0xFF;
        int luminance = (red * 299 + green * 587 + blue * 114) / 1000;
        return luminance >= threshold;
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
