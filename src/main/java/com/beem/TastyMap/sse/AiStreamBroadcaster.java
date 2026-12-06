package com.beem.TastyMap.sse;

import com.beem.TastyMap.rag.data.response.AiSessionSummaryResponse;
import com.beem.TastyMap.redis.RedisCacheService;
import com.beem.TastyMap.redis.RedisPubSubConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AiStreamBroadcaster {

    private static final Logger log = LoggerFactory.getLogger(AiStreamBroadcaster.class);
    private static final long BUFFER_TTL_SECONDS = 90L;

    private final RedisCacheService redisCacheService;
    private final ObjectMapper objectMapper;

    public AiStreamBroadcaster(RedisCacheService redisCacheService, ObjectMapper objectMapper) {
        this.redisCacheService = redisCacheService;
        this.objectMapper = objectMapper;
    }

    public void publish(Long userId, boolean isFinal, String eventName, Object payload) {
        try {
            String payloadJson = objectMapper.writeValueAsString(payload);
            AiSseBroadcastEvent envelope = new AiSseBroadcastEvent(userId, eventName, isFinal, payloadJson);
            redisCacheService.publish(RedisPubSubConfig.AI_SSE_TOPIC, envelope);
        } catch (Exception e) {
            log.error("❌ [Broadcaster] Pub/Sub yayın hatası (User: {}): {}", userId, e.getMessage());
        }
    }

    private String textBufferKey(String clientMessageId) {
        return "ai:stream:text:" + clientMessageId;
    }

    private String sessionBufferKey(String clientMessageId) {
        return "ai:stream:session:" + clientMessageId;
    }

    public void appendTokenToBuffer(String clientMessageId, String token) {
        if (clientMessageId == null) return;
        redisCacheService.appendRawString(textBufferKey(clientMessageId), token, BUFFER_TTL_SECONDS);
    }

    public void saveSessionToBuffer(String clientMessageId, AiSessionSummaryResponse summary) {
        if (clientMessageId == null || summary == null) return;
        redisCacheService.setQuietly(sessionBufferKey(clientMessageId), summary, BUFFER_TTL_SECONDS);
    }

    public String getBufferedText(String clientMessageId) {
        if (clientMessageId == null) return "";
        return redisCacheService.getRawString(textBufferKey(clientMessageId));
    }

    public AiSessionSummaryResponse getBufferedSession(String clientMessageId) {
        if (clientMessageId == null) return null;
        return redisCacheService.get(sessionBufferKey(clientMessageId), AiSessionSummaryResponse.class);
    }

    public void clearBuffers(String clientMessageId) {
        if (clientMessageId == null) return;
        try {
            redisCacheService.delete(textBufferKey(clientMessageId));
            redisCacheService.delete(sessionBufferKey(clientMessageId));
        } catch (Exception e) {
            log.warn("Stream buffer temizlenemedi: {}", e.getMessage());
        }
    }
}