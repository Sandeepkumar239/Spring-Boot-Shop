package com.interviewprep.shop.service;

import com.interviewprep.shop.dto.OrderDtos;
import com.interviewprep.shop.dto.OrderPlacedEvent;
import com.interviewprep.shop.entity.Customer;
import com.interviewprep.shop.entity.Order;
import com.interviewprep.shop.entity.OrderItem;
import com.interviewprep.shop.entity.Product;
import com.interviewprep.shop.exception.BusinessException;
import com.interviewprep.shop.exception.NotFoundException;
import com.interviewprep.shop.repository.CustomerRepository;
import com.interviewprep.shop.repository.OrderRepository;
import com.interviewprep.shop.repository.ProductRepository;
import com.interviewprep.shop.util.LogExecution;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Order service — the most concept-rich class in the project:
 *
 *   - @Transactional for atomicity (decrement stock + create order is all-or-nothing).
 *   - Optimistic locking on Product via @Version: parallel orders for the same SKU
 *     get an OptimisticLockException (handled in GlobalExceptionHandler -> 409).
 *   - @LogExecution AOP records timing of each placeOrder call.
 *   - Custom Micrometer Counter increments on every successful order.
 *   - Authorization is enforced at the controller (@PreAuthorize), but service also
 *     re-checks ownership on cancel for defence-in-depth.
 */
@Service
@Transactional(readOnly = true)
public class OrderService {

    private final OrderRepository orderRepo;
    private final ProductRepository productRepo;
    private final CustomerRepository customerRepo;
    private final ApplicationEventPublisher events;
    private final Counter ordersPlacedCounter;

    public OrderService(OrderRepository orderRepo,
                        ProductRepository productRepo,
                        CustomerRepository customerRepo,
                        ApplicationEventPublisher events,
                        MeterRegistry registry) {
        this.orderRepo = orderRepo;
        this.productRepo = productRepo;
        this.customerRepo = customerRepo;
        this.events = events;
        this.ordersPlacedCounter = Counter.builder("shop.orders.placed")
                .description("Number of orders successfully placed")
                .register(registry);
    }

    @Transactional
    @LogExecution("order.place")
    public Order placeOrder(String customerEmail, OrderDtos.PlaceOrderRequest req) {
        Customer customer = customerRepo.findByEmail(customerEmail)
                .orElseThrow(() -> new NotFoundException("Customer", customerEmail));

        Order order = new Order(customer);
        for (OrderDtos.PlaceOrderRequest.Line line : req.lines()) {
            Product product = productRepo.findById(line.productId())
                    .orElseThrow(() -> new NotFoundException("Product", line.productId()));
            if (product.getStock() < line.quantity()) {
                throw new BusinessException(
                        "Insufficient stock for " + product.getSku() +
                        " (requested " + line.quantity() + ", available " + product.getStock() + ")");
            }
            product.decreaseStock(line.quantity());          // dirty-checked & flushed at commit
            order.addItem(new OrderItem(product, line.quantity()));
        }
        Order saved = orderRepo.save(order);
        ordersPlacedCounter.increment();
        // Decoupled side-effects (email, audit, ...) live behind this event.
        // EmailService consumes it via @TransactionalEventListener(AFTER_COMMIT) + @Async.
        events.publishEvent(new OrderPlacedEvent(saved.getId(), customer.getEmail(), saved.getTotalAmount()));
        return saved;
    }

    public Order getOrder(Long id, String requesterEmail, boolean isAdmin) {
        Order order = orderRepo.findWithItemsById(id)
                .orElseThrow(() -> new NotFoundException("Order", id));
        if (!isAdmin && !order.getCustomer().getEmail().equals(requesterEmail)) {
            throw new BusinessException("You can only view your own orders");
        }
        return order;
    }

    public Page<Order> listMyOrders(String customerEmail, Pageable pageable) {
        Customer c = customerRepo.findByEmail(customerEmail)
                .orElseThrow(() -> new NotFoundException("Customer", customerEmail));
        return orderRepo.findByCustomerId(c.getId(), pageable);
    }

    @Transactional
    public Order cancel(Long id, String requesterEmail, boolean isAdmin) {
        Order order = orderRepo.findWithItemsById(id)
                .orElseThrow(() -> new NotFoundException("Order", id));
        if (!isAdmin && !order.getCustomer().getEmail().equals(requesterEmail)) {
            throw new BusinessException("You can only cancel your own orders");
        }
        if (order.getStatus() == Order.Status.CANCELLED) {
            throw new BusinessException("Order already cancelled");
        }
        order.getItems().forEach(i -> i.getProduct().increaseStock(i.getQuantity()));
        order.markCancelled();
        return order;
    }
}
