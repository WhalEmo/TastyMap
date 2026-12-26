package com.beem.TastyMap.ai;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class OllamaWarmupRunner {

    private final RestTemplate restTemplate;

    @Value("${spring.ai.ollama.url:http://localhost:11434}")
    private String ollamaUrl;

    @Value("${spring.ai.ollama.comment.options.model}")
    private String modelName;

    @Async("aiExecutor")
    @EventListener(ApplicationReadyEvent.class)
    public void warmupModel() {
        try {
            log.info("Ollama model warm-up başlatılıyor: {}", modelName);
            Map<String, Object> body = Map.of(
                    "model", modelName,
                    "prompt", "",
                    "keep_alive", -1,
                    "options", Map.of("num_ctx", 2048)
            );
            restTemplate.postForEntity(ollamaUrl + "/api/generate", body, String.class);
            log.info("Ollama model warm-up tamamlandı: {}", modelName);
        } catch (Exception e) {
            log.warn("Ollama warm-up sırasında hata (uygulama çalışmaya devam edecek): {}", e.getMessage());
        }
    }
}