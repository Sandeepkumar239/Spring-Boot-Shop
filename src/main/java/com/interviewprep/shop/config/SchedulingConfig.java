package com.interviewprep.shop.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Enables @Scheduled support. Spring creates a default single-threaded
 * ScheduledTaskRegistrar; for parallel scheduled tasks, define a
 * TaskScheduler bean (ThreadPoolTaskScheduler) — same idea as AsyncConfig.
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
