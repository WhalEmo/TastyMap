package com.beem.TastyMap.scanability.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "tastymap.scanability")
public class ScanabilityProperties {

    private int gridScale = 100;
    private String cacheKeyPrefix = "scanability:v1";
    private long waterSkipTtlSeconds = 604_800L;
    private long protectedAreaTtlSeconds = 259_200L;
    private long settledAllowTtlSeconds = 86_400L;
    private long unsettledDeferTtlSeconds = 3_600L;
    private long failOpenTtlSeconds = 300L;
    private int inMemoryMaxEntries = 10_000;
    private LandMask landMask = new LandMask();
    private Settlement settlement = new Settlement();

    public ScanabilityProperties() {
    }

    public int getGridScale() {
        return gridScale;
    }

    public void setGridScale(int gridScale) {
        if (gridScale > 0) {
            this.gridScale = gridScale;
        }
    }

    public String getCacheKeyPrefix() {
        return cacheKeyPrefix;
    }

    public void setCacheKeyPrefix(String cacheKeyPrefix) {
        if (cacheKeyPrefix != null && !cacheKeyPrefix.isBlank()) {
            this.cacheKeyPrefix = cacheKeyPrefix.trim();
        }
    }

    public long getWaterSkipTtlSeconds() {
        return waterSkipTtlSeconds;
    }

    public void setWaterSkipTtlSeconds(long waterSkipTtlSeconds) {
        if (waterSkipTtlSeconds > 0L) {
            this.waterSkipTtlSeconds = waterSkipTtlSeconds;
        }
    }

    public long getProtectedAreaTtlSeconds() {
        return protectedAreaTtlSeconds;
    }

    public void setProtectedAreaTtlSeconds(long protectedAreaTtlSeconds) {
        if (protectedAreaTtlSeconds > 0L) {
            this.protectedAreaTtlSeconds = protectedAreaTtlSeconds;
        }
    }

    public long getSettledAllowTtlSeconds() {
        return settledAllowTtlSeconds;
    }

    public void setSettledAllowTtlSeconds(long settledAllowTtlSeconds) {
        if (settledAllowTtlSeconds > 0L) {
            this.settledAllowTtlSeconds = settledAllowTtlSeconds;
        }
    }

    public long getUnsettledDeferTtlSeconds() {
        return unsettledDeferTtlSeconds;
    }

    public void setUnsettledDeferTtlSeconds(long unsettledDeferTtlSeconds) {
        if (unsettledDeferTtlSeconds > 0L) {
            this.unsettledDeferTtlSeconds = unsettledDeferTtlSeconds;
        }
    }

    public long getFailOpenTtlSeconds() {
        return failOpenTtlSeconds;
    }

    public void setFailOpenTtlSeconds(long failOpenTtlSeconds) {
        if (failOpenTtlSeconds > 0L) {
            this.failOpenTtlSeconds = failOpenTtlSeconds;
        }
    }

    public int getInMemoryMaxEntries() {
        return inMemoryMaxEntries;
    }

    public void setInMemoryMaxEntries(int inMemoryMaxEntries) {
        if (inMemoryMaxEntries > 0) {
            this.inMemoryMaxEntries = inMemoryMaxEntries;
        }
    }

    public LandMask getLandMask() {
        return landMask;
    }

    public void setLandMask(LandMask landMask) {
        if (landMask != null) {
            this.landMask = landMask;
        }
    }

    public Settlement getSettlement() {
        return settlement;
    }

    public void setSettlement(Settlement settlement) {
        if (settlement != null) {
            this.settlement = settlement;
        }
    }

    public static class LandMask {

        private boolean enabled = true;
        private String resourcePath = "scanability/land-mask.png";
        private boolean coastalToleranceEnabled = true;
        private int brightnessThreshold = 128;
        private boolean failOpenOnLoadError = true;

        public LandMask() {
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getResourcePath() {
            return resourcePath;
        }

        public void setResourcePath(String resourcePath) {
            if (resourcePath != null && !resourcePath.isBlank()) {
                this.resourcePath = resourcePath.trim();
            }
        }

        public boolean isCoastalToleranceEnabled() {
            return coastalToleranceEnabled;
        }

        public void setCoastalToleranceEnabled(boolean coastalToleranceEnabled) {
            this.coastalToleranceEnabled = coastalToleranceEnabled;
        }

        public int getBrightnessThreshold() {
            return brightnessThreshold;
        }

        public void setBrightnessThreshold(int brightnessThreshold) {
            if (brightnessThreshold >= 0 && brightnessThreshold <= 255) {
                this.brightnessThreshold = brightnessThreshold;
            }
        }

        public boolean isFailOpenOnLoadError() {
            return failOpenOnLoadError;
        }

        public void setFailOpenOnLoadError(boolean failOpenOnLoadError) {
            this.failOpenOnLoadError = failOpenOnLoadError;
        }
    }

    public static class Settlement {

        private boolean enabled = true;
        private String urbanPolygonsResourcePath = "scanability/urban-polygons.bin";
        private String settlementsResourcePath = "scanability/settlements.bin";
        private double skipThreshold = 0.05;
        private double allowThreshold = 0.20;
        private long remoteSkipTtlSeconds = 259_200L;
        private boolean failOpenOnLoadError = true;

        public Settlement() {
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getUrbanPolygonsResourcePath() {
            return urbanPolygonsResourcePath;
        }

        public void setUrbanPolygonsResourcePath(String urbanPolygonsResourcePath) {
            if (urbanPolygonsResourcePath != null && !urbanPolygonsResourcePath.isBlank()) {
                this.urbanPolygonsResourcePath = urbanPolygonsResourcePath.trim();
            }
        }

        public String getSettlementsResourcePath() {
            return settlementsResourcePath;
        }

        public void setSettlementsResourcePath(String settlementsResourcePath) {
            if (settlementsResourcePath != null && !settlementsResourcePath.isBlank()) {
                this.settlementsResourcePath = settlementsResourcePath.trim();
            }
        }

        public double getSkipThreshold() {
            return skipThreshold;
        }

        public void setSkipThreshold(double skipThreshold) {
            if (Double.isFinite(skipThreshold) && skipThreshold >= 0.0 && skipThreshold <= 1.0) {
                this.skipThreshold = skipThreshold;
            }
        }

        public double getAllowThreshold() {
            return allowThreshold;
        }

        public void setAllowThreshold(double allowThreshold) {
            if (Double.isFinite(allowThreshold) && allowThreshold >= 0.0 && allowThreshold <= 1.0) {
                this.allowThreshold = allowThreshold;
            }
        }

        public long getRemoteSkipTtlSeconds() {
            return remoteSkipTtlSeconds;
        }

        public void setRemoteSkipTtlSeconds(long remoteSkipTtlSeconds) {
            if (remoteSkipTtlSeconds > 0L) {
                this.remoteSkipTtlSeconds = remoteSkipTtlSeconds;
            }
        }

        public boolean isFailOpenOnLoadError() {
            return failOpenOnLoadError;
        }

        public void setFailOpenOnLoadError(boolean failOpenOnLoadError) {
            this.failOpenOnLoadError = failOpenOnLoadError;
        }
    }
}
