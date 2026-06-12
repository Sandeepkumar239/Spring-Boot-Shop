package com.interviewprep.shop.config;

import com.interviewprep.shop.entity.Customer;
import com.interviewprep.shop.entity.Product;
import com.interviewprep.shop.repository.CustomerRepository;
import com.interviewprep.shop.repository.ProductRepository;
import java.math.BigDecimal;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * CommandLineRunner runs once after the ApplicationContext is fully bootstrapped.
 * Gated on `app.bootstrap.seed-data=true` (default true in dev, false in prod).
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final ProductRepository products;
    private final CustomerRepository customers;
    private final PasswordEncoder encoder;
    private final AppProperties props;

    public DataSeeder(ProductRepository products,
                      CustomerRepository customers,
                      PasswordEncoder encoder,
                      AppProperties props) {
        this.products = products;
        this.customers = customers;
        this.encoder = encoder;
        this.props = props;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!props.bootstrap().seedData()) {
            log.info("Data seeding disabled (app.bootstrap.seed-data=false)");
            return;
        }
        if (customers.count() > 0) {
            log.info("Data already present; skipping seed");
            return;
        }
        customers.save(new Customer("Admin",  "admin@shop.local",
                encoder.encode("admin123"), Customer.Role.ADMIN));
        customers.save(new Customer("Alice",  "alice@shop.local",
                encoder.encode("alice123"), Customer.Role.USER));

        products.saveAll(List.of(
                new Product("Wireless Mouse", "MOU-001", new BigDecimal("25.00"), 100),
                new Product("Mechanical Keyboard", "KEY-001", new BigDecimal("95.00"), 50),
                new Product("27\" Monitor", "MON-001", new BigDecimal("310.00"), 20),
                new Product("USB-C Cable 2m", "CAB-001", new BigDecimal("9.50"), 200),
                new Product("Coffee Mug", "MUG-001", new BigDecimal("12.00"), 0)   // out of stock
        ));
        log.info("Seeded {} customers, {} products", customers.count(), products.count());
        log.info("Try: admin@shop.local/admin123 (ADMIN) or alice@shop.local/alice123 (USER)");
    }
}
