package com.interviewprep.shop.dto;

import java.math.BigDecimal;

/**
 * Domain event published by OrderService after a successful order placement.
 *
 * Consumed by {@code EmailService.onOrderPlaced} via {@code @TransactionalEventListener},
 * so the listener only fires AFTER the placeOrder transaction commits — preventing
 * "confirmation email sent for an order that was rolled back" bugs.
 *
 * Lives under dto/ to keep the project inside the strict 8-package template; in a
 * larger codebase you'd typically have a dedicated {@code event/} package.
 */
public record OrderPlacedEvent(Long orderId, String customerEmail, BigDecimal totalAmount) {
}
