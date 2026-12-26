package com.beem.TastyMap.rag.kafka;

import com.beem.TastyMap.rag.config.KafkaConfig;
import com.beem.TastyMap.rag.event.PlaceReindexEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class PlaceReindexProducer {

    private static final Logger log = LoggerFactory.getLogger(PlaceReindexProducer.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public PlaceReindexProducer(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handlePlaceReindexEvent(PlaceReindexEvent event) {
        try {
            String key = String.valueOf(event.placeDbId());
            String payload = objectMapper.writeValueAsString(event);

            kafkaTemplate.send(KafkaConfig.PLACE_REINDEX_TOPIC, key, payload)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("❌ Kafka'ya reindex mesajı gönderilemedi (PlaceDbId: {}): {}",
                                    event.placeDbId(), ex.getMessage());
                        } else {
                            log.info("📤 Kafka'ya reindex mesajı atıldı -> PlaceDbId: {}, Sebep: {}",
                                    event.placeDbId(), event.reason());
                        }
                    });
        } catch (Exception e) {
            log.error("❌ Reindex eventi JSON'a çevrilemedi (PlaceDbId: {}): {}",
                    event.placeDbId(), e.getMessage());
        }
    }
}