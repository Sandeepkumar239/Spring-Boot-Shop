package com.interviewprep.shop.controller;

import com.interviewprep.shop.dto.OrderDtos;
import com.interviewprep.shop.entity.Order;
import com.interviewprep.shop.service.OrderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.net.URI;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
@Validated
public class OrderController {

    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<OrderDtos.OrderResponse> place(@Valid @RequestBody OrderDtos.PlaceOrderRequest req,
                                                         Authentication auth) {
        Order saved = service.placeOrder(auth.getName(), req);
        return ResponseEntity
                .created(URI.create("/api/orders/" + saved.getId()))
                .body(OrderDtos.OrderResponse.from(saved));
    }

    @GetMapping("/{id}")
    public OrderDtos.OrderResponse get(@PathVariable @Positive Long id, Authentication auth) {
        return OrderDtos.OrderResponse.from(service.getOrder(id, auth.getName(), isAdmin(auth)));
    }

    @GetMapping("/me")
    public Page<OrderDtos.OrderResponse> myOrders(Authentication auth,
                                                  @PageableDefault(size = 10) Pageable pageable) {
        return service.listMyOrders(auth.getName(), pageable).map(OrderDtos.OrderResponse::from);
    }

    @PostMapping("/{id}/cancel")
    public OrderDtos.OrderResponse cancel(@PathVariable @Positive Long id, Authentication auth) {
        return OrderDtos.OrderResponse.from(service.cancel(id, auth.getName(), isAdmin(auth)));
    }

    private boolean isAdmin(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }
}
