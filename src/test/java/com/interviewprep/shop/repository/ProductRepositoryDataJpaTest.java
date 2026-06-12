package com.interviewprep.shop.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.interviewprep.shop.entity.Product;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.PageRequest;

/**
 * Slice test for the JPA layer:
 *   - Loads JPA + Hibernate + repositories + in-memory H2.
 *   - Skips controllers, security, services.
 *   - Each test runs in a transaction rolled back at the end.
 */
@DataJpaTest
class ProductRepositoryDataJpaTest {

    @Autowired TestEntityManager em;
    @Autowired ProductRepository repo;

    @Test
    void derived_query_searches_case_insensitively() {
        em.persist(new Product("Wireless Mouse", "M-1", new BigDecimal("25.00"), 10));
        em.persist(new Product("Mechanical Keyboard", "K-1", new BigDecimal("95.00"), 5));

        var result = repo.findByNameContainingIgnoreCase("MOUSE", PageRequest.of(0, 10));

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).getSku()).isEqualTo("M-1");
    }

    @Test
    void findBySku_returns_match() {
        em.persist(new Product("Cable", "C-1", new BigDecimal("9.50"), 100));
        assertThat(repo.findBySku("C-1")).isPresent();
    }
}
