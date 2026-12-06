package com.beem.TastyMap.redis;

import com.beem.TastyMap.sse.SseRedisSubscriber;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

@Configuration
public class RedisPubSubConfig {

    public static final String AI_SSE_TOPIC = "ai:sse:stream";

    @Bean
    public ChannelTopic aiSseTopic() {
        return new ChannelTopic(AI_SSE_TOPIC);
    }

    @Bean
    public RedisMessageListenerContainer redisMessageListenerContainer(
            RedisConnectionFactory connectionFactory,
            SseRedisSubscriber sseRedisSubscriber,
            ChannelTopic aiSseTopic
    ) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.addMessageListener(sseRedisSubscriber, aiSseTopic);
        return container;
    }
}