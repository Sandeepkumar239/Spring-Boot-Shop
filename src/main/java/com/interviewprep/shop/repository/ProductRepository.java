package com.interviewprep.shop.repository;

import com.interviewprep.shop.entity.Product;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ProductRepository extends JpaRepository<Product, Long> {

    /** Derived query — Spring Data parses the method name into JPQL. */
    Page<Product> findByNameContainingIgnoreCase(String fragment, Pageable pageable);

    Optional<Product> findBySku(String sku);

    /** Explicit JPQL via @Query. */
    @Query("select p from Product p where p.stock > 0")
    Page<Product> findInStock(Pageable pageable);

    /** Native query example. */
    @Query(value = "select count(*) from products where stock = 0", nativeQuery = true)
    long countOutOfStock();
}
