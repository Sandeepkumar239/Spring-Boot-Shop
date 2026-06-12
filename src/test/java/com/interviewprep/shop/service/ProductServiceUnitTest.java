package com.interviewprep.shop.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.interviewprep.shop.dto.ProductDtos;
import com.interviewprep.shop.entity.Product;
import com.interviewprep.shop.exception.NotFoundException;
import com.interviewprep.shop.repository.ProductRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Pure unit test — no Spring context, just Mockito.
 * Fast (millis), focused, exercises the service in isolation.
 */
@ExtendWith(MockitoExtension.class)
class ProductServiceUnitTest {

    @Mock ProductRepository repo;
    @Mock ExchangeRateClient exchangeRates;
    @InjectMocks ProductService service;

    @Test
    void getById_returns_product_when_found() {
        Product p = new Product("Mouse", "M-1", new BigDecimal("20.00"), 5);
        when(repo.findById(1L)).thenReturn(Optional.of(p));

        assertThat(service.getById(1L)).isSameAs(p);
    }

    @Test
    void getById_throws_NotFound_when_missing() {
        when(repo.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Product");
    }

    @Test
    void create_persists_and_returns_entity() {
        Product p = new Product("Cable", "C-1", new BigDecimal("9.50"), 10);
        when(repo.save(any(Product.class))).thenReturn(p);

        Product saved = service.create(new ProductDtos.CreateRequest(
                "Cable", "C-1", new BigDecimal("9.50"), 10));

        assertThat(saved.getSku()).isEqualTo("C-1");
    }
}
