package com.tomato.tomato_live.controller;

import com.tomato.tomato_live.entity.Rider;
import com.tomato.tomato_live.entity.User;
import com.tomato.tomato_live.enums.OrderStatus;
import com.tomato.tomato_live.exception.ResourceNotFoundException;
import com.tomato.tomato_live.repository.RiderRepository;
import com.tomato.tomato_live.repository.UserRepository;
import com.tomato.tomato_live.service.OrderStatusService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/riders/me/orders")
@PreAuthorize("hasRole('RIDER')")
public class RiderController {

    private final UserRepository userRepository;
    private final RiderRepository riderRepository;
    private final OrderStatusService orderStatusService;

    public RiderController(
            UserRepository userRepository,
            RiderRepository riderRepository,
            OrderStatusService orderStatusService) {
        this.userRepository = userRepository;
        this.riderRepository = riderRepository;
        this.orderStatusService = orderStatusService;
    }

    @PostMapping("/{orderId}/status")
    public ResponseEntity<OrderStatusResponse> updateAssignedOrder(
            @PathVariable UUID orderId,
            @Valid @RequestBody StatusRequest request,
            @AuthenticationPrincipal UserDetails principal) {
        User user = userRepository.findByEmail(principal.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Rider rider = riderRepository.findByUser_Id(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Rider profile not found"));

        var order = orderStatusService.updateRiderOrderStatus(
                orderId, rider.getId(), request.status());
        return ResponseEntity.ok(new OrderStatusResponse(order.getId(), order.getStatus()));
    }

    public record StatusRequest(@NotNull OrderStatus status) {}
    public record OrderStatusResponse(UUID orderId, OrderStatus status) {}
}
