package com.interviewprep.shop.config;

import com.interviewprep.shop.repository.ProductRepository;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Custom HealthIndicator — exposed under /actuator/health as "inventory".
 *
 * Component name = bean name minus "HealthIndicator" suffix (so "inventory").
 * Aggregate /actuator/health is DOWN if ANY contributor reports DOWN.
 */
@Component
public class InventoryHealthIndicator implements HealthIndicator {

    private final ProductRepository repo;

    public InventoryHealthIndicator(ProductRepository repo) {
        this.repo = repo;
    }

    @Override
    public Health health() {
        long outOfStock = repo.countOutOfStock();
        long total = repo.count();
        if (total == 0) {
            return Health.up().withDetail("note", "no products yet").build();
        }
        boolean degraded = outOfStock * 2 > total;       // > 50% out of stock
        Health.Builder b = degraded ? Health.down() : Health.up();
        return b.withDetail("totalProducts", total)
                .withDetail("outOfStock",    outOfStock)
                .build();
    }
}
