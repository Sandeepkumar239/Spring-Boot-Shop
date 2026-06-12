package com.interviewprep.shop.service;

import com.interviewprep.shop.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Demonstrates @Scheduled in two common flavours.
 *
 * Three ways to schedule:
 *   - fixedRate     — run every N ms regardless of how long the task takes
 *   - fixedDelay    — wait N ms AFTER the previous task finishes
 *   - cron          — Unix-style cron expression (sec min hour day-of-month month day-of-week)
 *
 * Caveats:
 *   - By default a single thread runs all @Scheduled methods sequentially. For parallelism
 *     define a TaskScheduler bean (ThreadPoolTaskScheduler) — see SchedulingConfig.
 *   - In a multi-instance deployment, EVERY instance fires the scheduled job. Use ShedLock
 *     or similar for distributed cron locking in production.
 */
@Component
public class LowStockReportScheduler {

    private static final Logger log = LoggerFactory.getLogger(LowStockReportScheduler.class);

    private final ProductRepository products;

    public LowStockReportScheduler(ProductRepository products) {
        this.products = products;
    }

    /**
     * Demo heartbeat — every 60 seconds with 30s initial delay (so it doesn't fire
     * immediately on startup before the data seeder has run).
     */
    @Scheduled(fixedRate = 60_000, initialDelay = 30_000)
    public void heartbeat() {
        log.debug("[scheduled] heartbeat — app is alive");
    }

    /**
     * Inventory check — daily at 09:00 on weekdays (Mon–Fri).
     * Cron syntax: second minute hour day-of-month month day-of-week
     * In a real system this would email the result to the admin team.
     */
    @Scheduled(cron = "0 0 9 * * MON-FRI")
    public void dailyInventoryReport() {
        long total = products.count();
        long outOfStock = products.countOutOfStock();
        log.info("[scheduled] Daily inventory report: {}/{} products are out of stock",
                outOfStock, total);
    }
}
