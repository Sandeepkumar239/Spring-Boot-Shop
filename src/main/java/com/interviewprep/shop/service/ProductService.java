package com.interviewprep.shop.service;

import com.interviewprep.shop.config.CachingConfig;
import com.interviewprep.shop.dto.ProductDtos;
import com.interviewprep.shop.entity.Product;
import com.interviewprep.shop.exception.NotFoundException;
import com.interviewprep.shop.repository.ProductRepository;
import com.interviewprep.shop.util.LogExecution;
import java.math.BigDecimal;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service-layer transactions + caching demo.
 *
 *   @Transactional(readOnly = true) at the class -> all reads run in a read-only tx
 *     (Hibernate skips dirty-checking, more efficient).
 *   Individual write methods override with @Transactional.
 *
 * @Cacheable / @CacheEvict are AOP-based — only effective when called through the proxy
 *   (i.e., from a different bean), not via self-invocation.
 */
@Service
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository repo;
    private final ExchangeRateClient exchangeRates;

    public ProductService(ProductRepository repo, ExchangeRateClient exchangeRates) {
        this.repo = repo;
        this.exchangeRates = exchangeRates;
    }

    @LogExecution("product.getById")
    @Cacheable(value = CachingConfig.PRODUCTS_CACHE, key = "#id")
    public Product getById(Long id) {
        return repo.findById(id).orElseThrow(() -> new NotFoundException("Product", id));
    }

    public Page<Product> search(String q, Pageable pageable) {
        return (q == null || q.isBlank())
                ? repo.findAll(pageable)
                : repo.findByNameContainingIgnoreCase(q, pageable);
    }

    @Transactional
    @CacheEvict(value = CachingConfig.PRODUCTS_CACHE, allEntries = true)
    public Product create(ProductDtos.CreateRequest req) {
        Product p = new Product(req.name(), req.sku(), req.price(), req.stock());
        return repo.save(p);
    }

    @Transactional
    @CacheEvict(value = CachingConfig.PRODUCTS_CACHE, key = "#id")
    public Product update(Long id, ProductDtos.UpdateRequest req) {
        Product p = repo.findById(id).orElseThrow(() -> new NotFoundException("Product", id));
        p.setName(req.name());
        p.setPrice(req.price());
        p.setStock(req.stock());
        return p;                  // dirty-checked & flushed on tx commit
    }

    @Transactional
    @CacheEvict(value = CachingConfig.PRODUCTS_CACHE, key = "#id")
    public void delete(Long id) {
        if (!repo.existsById(id)) throw new NotFoundException("Product", id);
        repo.deleteById(id);
    }

    /**
     * Combines DB access with an outbound HTTP call protected by Resilience4j @Retry.
     * Note: calls repo.findById directly (not the cached getById) to avoid the
     * self-invocation pitfall that would bypass the proxy.
     */
    public BigDecimal getPriceInInr(Long id) {
        Product p = repo.findById(id).orElseThrow(() -> new NotFoundException("Product", id));
        return exchangeRates.usdToInr(p.getPrice());
    }
}
