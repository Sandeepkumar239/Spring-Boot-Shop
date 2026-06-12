package com.interviewprep.shop.repository;

import com.interviewprep.shop.entity.Order;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {

    /**
     * @EntityGraph defeats the N+1 problem — loads order + items + each item's product
     * in a single JOIN instead of 1 + N queries when iterating items.
     */
    @EntityGraph(attributePaths = {"items", "items.product"})
    Optional<Order> findWithItemsById(Long id);

    @EntityGraph(attributePaths = {"items"})
    Page<Order> findByCustomerId(Long customerId, Pageable pageable);

    @Query("select o from Order o where o.customer.email = :email")
    List<Order> findByCustomerEmail(@Param("email") String email);
}
