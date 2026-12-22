package com.beem.TastyMap.interaction.config;

import java.util.concurrent.Executor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
@EnableAsync
public class InteractionAsyncConfig {

    public static final String INTERACTION_TASK_EXECUTOR = "interactionTaskExecutor";

    private static final Logger log = LoggerFactory.getLogger(InteractionAsyncConfig.class);

    private static final int CORE_POOL_SIZE = 2;
    private static final int MAX_POOL_SIZE = 5;
    private static final int QUEUE_CAPACITY = 500;
    private static final int AWAIT_TERMINATION_SECONDS = 10;
    private static final String THREAD_NAME_PREFIX = "interaction-async-";

    @Bean(name = INTERACTION_TASK_EXECUTOR)
    public Executor interactionTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(CORE_POOL_SIZE);
        executor.setMaxPoolSize(MAX_POOL_SIZE);
        executor.setQueueCapacity(QUEUE_CAPACITY);
        executor.setThreadNamePrefix(THREAD_NAME_PREFIX);
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(AWAIT_TERMINATION_SECONDS);
        executor.setRejectedExecutionHandler((runnable, poolExecutor) ->
                log.warn(
                        "Interaction async queue is full (active={}, queueSize={}); dropping tracking task to protect main flow",
                        poolExecutor.getActiveCount(),
                        poolExecutor.getQueue().size()
                )
        );
        executor.initialize();
        return executor;
    }
}
