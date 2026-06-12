package com.interviewprep.shop.dto;

import com.interviewprep.shop.entity.Order;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class OrderDtos {

    private OrderDtos() {}

    public record PlaceOrderRequest(@NotEmpty @Valid List<Line> lines) {
        public record Line(@NotNull Long productId, @Positive int quantity) {}
    }

    public record OrderItemResponse(Long productId, String productName, int quantity,
                                    BigDecimal unitPrice, BigDecimal lineTotal) {}

    public record OrderResponse(Long id, String customerEmail, String status,
                                BigDecimal totalAmount, Instant createdAt,
                                List<OrderItemResponse> items) {
        public static OrderResponse from(Order o) {
            List<OrderItemResponse> items = o.getItems().stream()
                    .map(i -> new OrderItemResponse(
                            i.getProduct().getId(),
                            i.getProduct().getName(),
                            i.getQuantity(),
                            i.getUnitPrice(),
                            i.lineTotal()))
                    .toList();
            return new OrderResponse(
                    o.getId(),
                    o.getCustomer().getEmail(),
                    o.getStatus().name(),
                    o.getTotalAmount(),
                    o.getCreatedAt(),
                    items);
        }
    }
}
