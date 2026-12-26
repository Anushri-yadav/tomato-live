package com.tomato.tomato_live.controller;

import com.tomato.tomato_live.dto.RiderRequestDTO;
import com.tomato.tomato_live.dto.RiderAvailabilityDTO;
import com.tomato.tomato_live.dto.RiderLocationDTO;
import com.tomato.tomato_live.dto.RiderResponseDTO;
import com.tomato.tomato_live.entity.Rider;
import com.tomato.tomato_live.entity.User;
import com.tomato.tomato_live.enums.OrderStatus;
import com.tomato.tomato_live.exception.ResourceNotFoundException;
import com.tomato.tomato_live.repository.UserRepository;
import com.tomato.tomato_live.service.RiderService;
import com.tomato.tomato_live.service.OrderStatusService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/riders")
public class RiderController {

    private final UserRepository userRepository;
    private final RiderService riderService;
    private final OrderStatusService orderStatusService;

    public RiderController(
            UserRepository userRepository,
            RiderService riderService,
            OrderStatusService orderStatusService) {
        this.userRepository = userRepository;
        this.riderService = riderService;
        this.orderStatusService = orderStatusService;
    }

    private User getAuthenticatedUser(UserDetails principal) {
        return userRepository.findByEmail(principal.getUsername())
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));
    }

    private RiderResponseDTO toResponse(Rider rider) {
        return new RiderResponseDTO(
                rider.getId(),
                rider.getUser().getId(),
                rider.getUser().getName(),
                rider.getUser().getEmail(),
                rider.getCapacity(),
                rider.getCurrentLoad(),
                rider.getOnline(),
                rider.getLatitude(),
                rider.getLongitude(),
                rider.getLastLocationAt(),
                rider.getVersion()
        );
    }

    @PostMapping("/me/profile")
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<RiderResponseDTO> createProfile(
            @Valid @RequestBody RiderRequestDTO request,
            @AuthenticationPrincipal UserDetails principal) {

        User user = getAuthenticatedUser(principal);

        Rider rider = riderService.createRider(
                user.getId(), request.getCapacity());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(toResponse(rider));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<RiderResponseDTO> getMyProfile(
            @AuthenticationPrincipal UserDetails principal) {

        User user = getAuthenticatedUser(principal);

        return ResponseEntity.ok(
                toResponse(riderService.getRiderByUserId(user.getId())));
    }

    @PutMapping("/me/availability")
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<RiderResponseDTO> updateAvailability(
            @Valid @RequestBody RiderAvailabilityDTO request,
            @AuthenticationPrincipal UserDetails principal) {

        User user = getAuthenticatedUser(principal);
        Rider rider = riderService.getRiderByUserId(user.getId());

        Rider updated = riderService.updateAvailability(
                rider.getId(), request.getOnline());

        return ResponseEntity.ok(toResponse(updated));
    }

    @PutMapping("/me/location")
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<RiderResponseDTO> updateLocation(
            @Valid @RequestBody RiderLocationDTO request,
            @AuthenticationPrincipal UserDetails principal) {

        User user = getAuthenticatedUser(principal);
        Rider rider = riderService.getRiderByUserId(user.getId());

        Rider updated = riderService.updateLocation(
                rider.getId(),
                request.getLatitude(),
                request.getLongitude());

        return ResponseEntity.ok(toResponse(updated));
    }

    @PostMapping("/me/orders/{orderId}/status")
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<OrderStatusResponse> updateAssignedOrder(
            @PathVariable UUID orderId,
            @Valid @RequestBody StatusRequest request,
            @AuthenticationPrincipal UserDetails principal) {

        User user = getAuthenticatedUser(principal);
        Rider rider = riderService.getRiderByUserId(user.getId());

        var order = orderStatusService.updateRiderOrderStatus(
                orderId, rider.getId(), request.status());

        return ResponseEntity.ok(
                new OrderStatusResponse(order.getId(), order.getStatus()));
    }

    public record StatusRequest(@NotNull OrderStatus status) {}

    public record OrderStatusResponse(
            UUID orderId,
            OrderStatus status) {}
}