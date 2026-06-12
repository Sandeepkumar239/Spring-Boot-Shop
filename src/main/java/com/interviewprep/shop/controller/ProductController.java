package com.interviewprep.shop.controller;

import com.interviewprep.shop.dto.ProductDtos;
import com.interviewprep.shop.entity.Product;
import com.interviewprep.shop.service.ProductService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.net.URI;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Demonstrates:
 *   - REST verbs + ResponseEntity (201 + Location header)
 *   - Pagination via Spring Data's Pageable resolver (?page=0&size=10&sort=name,asc)
 *   - @Valid for body validation, @Validated + @Positive for path/query validation
 *   - @PreAuthorize for role-based method security
 */
@RestController
@RequestMapping("/api/products")
@Validated
public class ProductController {

    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    @GetMapping
    public Page<ProductDtos.ProductResponse> list(
            @RequestParam(required = false) String q,
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return service.search(q, pageable).map(ProductDtos.ProductResponse::from);
    }

    @GetMapping("/{id}")
    public ProductDtos.ProductResponse get(@PathVariable @Positive Long id) {
        return ProductDtos.ProductResponse.from(service.getById(id));
    }

    /**
     * Calls an external exchange-rate API (Frankfurter) through WebClient,
     * protected by Resilience4j @Retry with a fallback rate.
     */
    @GetMapping("/{id}/price-in-inr")
    public Map<String, Object> priceInInr(@PathVariable @Positive Long id) {
        BigDecimal inr = service.getPriceInInr(id);
        return Map.of("productId", id, "currency", "INR", "amount", inr);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductDtos.ProductResponse> create(@Valid @RequestBody ProductDtos.CreateRequest req) {
        Product saved = service.create(req);
        return ResponseEntity
                .created(URI.create("/api/products/" + saved.getId()))
                .body(ProductDtos.ProductResponse.from(saved));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ProductDtos.ProductResponse update(@PathVariable @Positive Long id,
                                              @Valid @RequestBody ProductDtos.UpdateRequest req) {
        return ProductDtos.ProductResponse.from(service.update(id, req));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable @Positive Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
