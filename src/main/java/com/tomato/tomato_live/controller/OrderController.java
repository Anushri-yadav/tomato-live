package com.tomato.tomato_live.controller;

import com.tomato.tomato_live.dto.OrderRequestDTO;
import com.tomato.tomato_live.dto.OrderResponseDTO;
import com.tomato.tomato_live.entity.Order;
import com.tomato.tomato_live.entity.User;
import com.tomato.tomato_live.enums.OrderStatus;
import com.tomato.tomato_live.exception.ResourceNotFoundException;
import com.tomato.tomato_live.repository.OrderRepository;
import com.tomato.tomato_live.repository.UserRepository;
import com.tomato.tomato_live.service.OrderService;
import com.tomato.tomato_live.service.OrderStatusService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderRepository orderRepository;
    private final OrderStatusService orderStatusService;
    private final OrderService orderService;
    private final UserRepository userRepository;

    public OrderController(
            OrderRepository orderRepository,
            OrderStatusService orderStatusService,
            OrderService orderService,
            UserRepository userRepository) {

        this.orderRepository = orderRepository;
        this.orderStatusService = orderStatusService;
        this.orderService = orderService;
        this.userRepository = userRepository;
    }

    // Create order
    @PostMapping
    public ResponseEntity<OrderResponseDTO> createOrder(
            @Valid @RequestBody OrderRequestDTO request,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @AuthenticationPrincipal UserDetails userDetails) {

        User customer = userRepository
                .findByEmail(userDetails.getUsername())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Customer not found"));

        OrderResponseDTO response = orderService.createOrder(
                request,
                customer,
                idempotencyKey
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Get order
    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getOrder(
            @PathVariable UUID id) {

        Order order = orderRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Order not found"));

        return ResponseEntity.ok(mapToResponse(order));
    }

    @PostMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('RESTAURANT', 'ADMIN')")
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