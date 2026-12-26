package com.beem.TastyMap.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

@Configuration
@EnableAsync
// executor tomcat thread yerine ayrı bir threade devreder
public class AsyncConfig {
    @Bean(name = "aiExecutor")
    public Executor aiExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);// aynı anda ollamaya gidecek is sayısı
        executor.setMaxPoolSize(4);//pik durumunda max eszamanlı iş
        executor.setQueueCapacity(100); // bekleyen istek kuyrugu
        executor.setThreadNamePrefix("AiWorker-");
        executor.initialize();
        return executor;
    }
}
