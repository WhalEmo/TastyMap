package com.beem.TastyMap.rag.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    public static final String RESTAURANT_AI_REQUESTS_TOPIC = "restaurant-ai-requests";
    public static final String PLACE_REINDEX_TOPIC = "place-reindex-requests";

    @Bean
    public NewTopic restaurantAiRequestsTopic() {
        return TopicBuilder.name(RESTAURANT_AI_REQUESTS_TOPIC)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic placeReindexTopic() {
        return TopicBuilder.name(PLACE_REINDEX_TOPIC)
                .partitions(3)
                .replicas(1)
                .build();
    }
}