package com.beem.TastyMap.scanability.config;

import com.beem.TastyMap.scanability.cache.InMemoryScanDecisionCache;
import com.beem.TastyMap.scanability.cache.PngLandMaskAdapter;
import com.beem.TastyMap.scanability.cache.ScanDecisionCachePort;
import com.beem.TastyMap.scanability.cache.VectorSettlementMaskAdapter;
import com.beem.TastyMap.scanability.port.LandMaskPort;
import com.beem.TastyMap.scanability.port.SettlementMaskPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(ScanabilityProperties.class)
public class ScanabilityConfig {

    private static final Logger log = LoggerFactory.getLogger(ScanabilityConfig.class);

    @Bean(name = "inMemoryScanDecisionCache")
    public ScanDecisionCachePort inMemoryScanDecisionCache(ScanabilityProperties properties) {
        log.debug("Registering fallback InMemoryScanDecisionCache (maxEntries={})", properties.getInMemoryMaxEntries());
        return new InMemoryScanDecisionCache(properties.getInMemoryMaxEntries());
    }

    @Bean(name = "landMaskPort")
    @ConditionalOnMissingBean(LandMaskPort.class)
    @ConditionalOnProperty(
            prefix = "tastymap.scanability.land-mask",
            name = "enabled",
            havingValue = "true",
            matchIfMissing = true
    )
    public LandMaskPort landMaskPort(ScanabilityProperties properties) {
        ScanabilityProperties.LandMask config = properties.getLandMask();
        try {
            return new PngLandMaskAdapter(
                    config.getResourcePath(),
                    config.isCoastalToleranceEnabled(),
                    config.getBrightnessThreshold()
            );
        } catch (Exception ex) {
            if (config.isFailOpenOnLoadError()) {
                log.error(
                        "Failed to load land mask PNG from classpath '{}'. Falling back to fail-open LandMaskPort "
                                + "(valid coordinates treated as land) because "
                                + "tastymap.scanability.land-mask.fail-open-on-load-error=true. "
                                + "Place a valid equirectangular PNG at src/main/resources/{}.",
                        config.getResourcePath(),
                        config.getResourcePath(),
                        ex
                );
                return new FailOpenLandMaskPort();
            }

            log.error(
                    "Failed to load land mask PNG from classpath '{}' and fail-open is disabled "
                            + "(tastymap.scanability.land-mask.fail-open-on-load-error=false). Aborting startup.",
                    config.getResourcePath(),
                    ex
            );
            throw ex instanceof RuntimeException runtimeEx
                    ? runtimeEx
                    : new IllegalStateException("Failed to initialize LandMaskPort", ex);
        }
    }

    @Bean(name = "settlementMaskPort")
    @ConditionalOnMissingBean(SettlementMaskPort.class)
    @ConditionalOnProperty(
            prefix = "tastymap.scanability.settlement",
            name = "enabled",
            havingValue = "true",
            matchIfMissing = true
    )
    public SettlementMaskPort settlementMaskPort(ScanabilityProperties properties) {
        ScanabilityProperties.Settlement config = properties.getSettlement();
        try {
            return new VectorSettlementMaskAdapter(
                    config.getUrbanPolygonsResourcePath(),
                    config.getSettlementsResourcePath()
            );
        } catch (Exception ex) {
            if (config.isFailOpenOnLoadError()) {
                log.error(
                        "Failed to load vector settlement mask binaries from classpath ('{}', '{}'). "
                                + "Disabling SettlementMaskPort (fail-open mode) because "
                                + "tastymap.scanability.settlement.fail-open-on-load-error=true. "
                                + "Ensure src/main/resources/{} and src/main/resources/{} exist and are valid.",
                        config.getUrbanPolygonsResourcePath(),
                        config.getSettlementsResourcePath(),
                        config.getUrbanPolygonsResourcePath(),
                        config.getSettlementsResourcePath(),
                        ex
                );
                return null;
            }

            log.error(
                    "Failed to load vector settlement mask binaries from classpath ('{}', '{}') and fail-open is "
                            + "disabled (tastymap.scanability.settlement.fail-open-on-load-error=false). "
                            + "Aborting startup.",
                    config.getUrbanPolygonsResourcePath(),
                    config.getSettlementsResourcePath(),
                    ex
            );
            throw ex instanceof RuntimeException runtimeEx
                    ? runtimeEx
                    : new IllegalStateException("Failed to initialize SettlementMaskPort", ex);
        }
    }

    private static final class FailOpenLandMaskPort implements LandMaskPort {

        @Override
        public boolean isLand(double lat, double lng) {
            return Double.isFinite(lat)
                    && Double.isFinite(lng)
                    && lat >= -90.0
                    && lat <= 90.0
                    && lng >= -180.0
                    && lng <= 180.0;
        }
    }
}
