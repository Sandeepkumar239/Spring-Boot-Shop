package com.interviewprep.shop.service;

import com.interviewprep.shop.dto.OrderPlacedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Simulated email sender — demonstrates three commonly-asked Spring concepts in one place:
 *
 *   1. @TransactionalEventListener(phase = AFTER_COMMIT)
 *        - Receives OrderPlacedEvent ONLY after the placeOrder transaction commits.
 *        - If the transaction rolls back, this listener never fires (no confirmation
 *          email for a non-existent order).
 *        - Phases also available: BEFORE_COMMIT, AFTER_ROLLBACK, AFTER_COMPLETION.
 *
 *   2. @Async (combined with the above)
 *        - The listener runs on the "shop-async-*" thread pool (see AsyncConfig),
 *          so the HTTP response to the customer isn't blocked while the email is sent.
 *        - @Async returns immediately to the caller; for a return value, use Future / CompletableFuture.
 *        - Self-invocation pitfall applies: calling an @Async method from the same class
 *          bypasses the proxy and runs synchronously.
 *
 *   3. Decoupling via events
 *        - OrderService no longer needs to know about email logic; adding SMS or push
 *          notifications later means writing another listener — zero changes to OrderService.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    @Async("applicationTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderPlaced(OrderPlacedEvent event) {
        log.info("[email-mock] Sending order confirmation for order #{} to {} (total: {})",
                event.orderId(), event.customerEmail(), event.totalAmount());
        try {
            Thread.sleep(200); // pretend network/SMTP latency
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        log.info("[email-mock] Confirmation for order #{} delivered (thread: {})",
                event.orderId(), Thread.currentThread().getName());
    }
}
