package com.beem.TastyMap.scanability.config;

import com.beem.TastyMap.redis.RedisCacheService;
import com.beem.TastyMap.scanability.cache.RedisScanDecisionCacheAdapter;
import com.beem.TastyMap.scanability.cache.ScanDecisionCachePort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
@ConditionalOnClass(name = "com.beem.TastyMap.redis.RedisCacheService")
public class ScanabilityRedisCacheConfig {

    private static final Logger log = LoggerFactory.getLogger(ScanabilityRedisCacheConfig.class);

    @Bean(name = "redisScanDecisionCacheAdapter")
    @Primary
    @ConditionalOnBean(RedisCacheService.class)
    public ScanDecisionCachePort redisScanDecisionCacheAdapter(RedisCacheService redisCacheService) {
        log.info("RedisCacheService detected; activating primary RedisScanDecisionCacheAdapter for scanability");
        return new RedisScanDecisionCacheAdapter(redisCacheService);
    }
}
