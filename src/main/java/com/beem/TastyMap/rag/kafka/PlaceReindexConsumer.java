package com.beem.TastyMap.rag.kafka;

import com.beem.TastyMap.rag.config.KafkaConfig;
import com.beem.TastyMap.rag.event.PlaceReindexEvent;
import com.beem.TastyMap.rag.service.RestaurantIndexingService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.retrytopic.TopicSuffixingStrategy;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Component;

@Component
public class PlaceReindexConsumer {

    private static final Logger log = LoggerFactory.getLogger(PlaceReindexConsumer.class);

    private final RestaurantIndexingService indexingService;
    private final ObjectMapper objectMapper;

    public PlaceReindexConsumer(RestaurantIndexingService indexingService, ObjectMapper objectMapper) {
        this.indexingService = indexingService;
        this.objectMapper = objectMapper;
    }

    @RetryableTopic(
            attempts = "3",
            backoff = @Backoff(delay = 5000, multiplier = 2.0), // 5sn -> 10sn -> DLT
            topicSuffixingStrategy = TopicSuffixingStrategy.SUFFIX_WITH_INDEX_VALUE
    )
    @KafkaListener(
            topics = KafkaConfig.PLACE_REINDEX_TOPIC,
            groupId = "place-reindex-group",
            concurrency = "1"
    )
    public void consume(String message) throws Exception {
        PlaceReindexEvent event = objectMapper.readValue(message, PlaceReindexEvent.class);
        log.info("📥 Reindex işi alındı -> PlaceDbId: {}, Sebep: {}", event.placeDbId(), event.reason());

        indexingService.reindexSinglePlaceIfNeeded(event.placeDbId());
    }

    @DltHandler
    public void handleDlt(String message, @Header(KafkaHeaders.RECEIVED_TOPIC) String topic) {
        log.error("🚨 [DLT] 3 denemede de indekslenemedi! Topic: {}, Mesaj: {}", topic, message);
    }
}