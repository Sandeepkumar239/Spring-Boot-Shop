package com.interviewprep.shop.config;

import java.util.concurrent.Executor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * Enables @Async support and tunes the executor that runs the async tasks.
 *
 * Key points to know for interviews:
 *  - @EnableAsync activates a BeanPostProcessor that wraps @Async methods in a proxy.
 *  - @Async only works when invoked from OUTSIDE the bean (same self-invocation pitfall as @Cacheable / @Transactional).
 *  - The default executor (SimpleAsyncTaskExecutor) creates a new thread per call — NEVER use it in production.
 *    Always supply a bounded ThreadPoolTaskExecutor.
 *  - Bean name "applicationTaskExecutor" is Spring Boot's convention; @Async picks it up by default.
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    @Bean(name = "applicationTaskExecutor")
    public Executor applicationTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(8);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("shop-async-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(20);
        executor.initialize();
        return executor;
    }
}
