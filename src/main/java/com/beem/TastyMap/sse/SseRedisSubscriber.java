package com.beem.TastyMap.sse;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
public class SseRedisSubscriber implements MessageListener {

    private static final Logger log = LoggerFactory.getLogger(SseRedisSubscriber.class);

    private final SseEmitterManager sseEmitterManager;
    private final ObjectMapper objectMapper;

    public SseRedisSubscriber(SseEmitterManager sseEmitterManager, ObjectMapper objectMapper) {
        this.sseEmitterManager = sseEmitterManager;
        this.objectMapper = objectMapper;
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {
        try {
            String raw = new String(message.getBody(), StandardCharsets.UTF_8);
            AiSseBroadcastEvent event = objectMapper.readValue(raw, AiSseBroadcastEvent.class);

            // Kullanıcı bu instance'a bağlı değilse hiçbir iş yapma
            if (!sseEmitterManager.isClientConnected(event.userId())) {
                return;
            }

            JsonNode payloadNode = objectMapper.readTree(event.payloadJson());
            sseEmitterManager.sendToUser(event.userId(), event.isFinal(), event.eventName(), payloadNode);
        } catch (Exception e) {
            log.error("❌ [Redis PubSub] SSE olayı işlenemedi: {}", e.getMessage());
        }
    }
}