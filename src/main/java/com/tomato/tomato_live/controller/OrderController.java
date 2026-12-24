package com.tomato.tomato_live.controller;

import com.tomato.tomato_live.entity.Order;
import com.tomato.tomato_live.enums.OrderStatus;
import com.tomato.tomato_live.repository.OrderRepository;
import com.tomato.tomato_live.service.OrderStatusService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderRepository orderRepository;
    private final OrderStatusService orderStatusService;

    public OrderController(
            OrderRepository orderRepository,
            OrderStatusService orderStatusService) {

        this.orderRepository = orderRepository;
        this.orderStatusService = orderStatusService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getOrder(
            @PathVariable UUID id) {

        Order order = orderRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Order not found"));

        return ResponseEntity.ok(mapToResponse(order));
    }

    @PostMapping("/{id}/status")
    public ResponseEntity<OrderResponse> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody StatusRequest request) {

        Order order = orderStatusService.updateOrderStatus(
                id,
                request.status()
        );

        return ResponseEntity.ok(mapToResponse(order));
    }

    private OrderResponse mapToResponse(Order order) {

        return new OrderResponse(
                order.getId(),
                order.getTotalAmount(),
                order.getStatus(),
                order.getCreatedAt()
        );
    }

    public record StatusRequest(
            @NotNull OrderStatus status
    ) {}

    public record OrderResponse(
            UUID orderId,
            BigDecimal totalAmount,
            OrderStatus status,
            LocalDateTime createdAt
    ) {}
}