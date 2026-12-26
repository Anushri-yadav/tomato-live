package com.tomato.tomato_live.controller;

import com.fasterxml.jackson.annotation.JsonProperty;

import com.tomato.tomato_live.dto.RiderRequestDTO;
import com.tomato.tomato_live.dto.RiderAvailabilityDTO;
import com.tomato.tomato_live.dto.RiderLocationDTO;
import com.tomato.tomato_live.dto.RiderResponseDTO;

import com.tomato.tomato_live.entity.Rider;
import com.tomato.tomato_live.entity.User;
import com.tomato.tomato_live.entity.DeliveryOffer;

import com.tomato.tomato_live.enums.OrderStatus;

import com.tomato.tomato_live.exception.BadRequestException;
import com.tomato.tomato_live.exception.ResourceNotFoundException;

import com.tomato.tomato_live.repository.UserRepository;

import com.tomato.tomato_live.service.RiderService;
import com.tomato.tomato_live.service.OrderStatusService;
import com.tomato.tomato_live.service.DeliveryOfferService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/riders")
public class RiderController {

    private final UserRepository userRepository;
    private final RiderService riderService;
    private final OrderStatusService orderStatusService;
    private final DeliveryOfferService deliveryOfferService;

    public RiderController(
            UserRepository userRepository,
            RiderService riderService,
            OrderStatusService orderStatusService,
            DeliveryOfferService deliveryOfferService) {

        this.userRepository = userRepository;
        this.riderService = riderService;
        this.orderStatusService = orderStatusService;
        this.deliveryOfferService = deliveryOfferService;
    }

    private User getAuthenticatedUser(UserDetails principal) {
        return userRepository.findByEmail(principal.getUsername())
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));
    }

    private Rider getAuthenticatedRider(
            UUID riderId,
            UserDetails principal) {

        User user = getAuthenticatedUser(principal);
        Rider rider = riderService.getRiderByUserId(user.getId());

        if (!rider.getId().equals(riderId)) {
            throw new BadRequestException(
                    "You cannot access another rider's resources");
        }

        return rider;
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

    // Existing location endpoint
    @PutMapping("/me/location")
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<RiderResponseDTO> updateMyLocation(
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

    // Required hackathon endpoint: POST /api/riders/{id}/location
    @PostMapping("/{id}/location")
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<RiderResponseDTO> updateRiderLocation(
            @PathVariable UUID id,
            @Valid @RequestBody RiderLocationDTO request,
            @AuthenticationPrincipal UserDetails principal) {

        Rider rider = getAuthenticatedRider(id, principal);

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

    // Required hackathon endpoint: Accept delivery offer
    @PostMapping("/{id}/offers/{offerId}/accept")
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<OfferResponse> acceptOffer(
            @PathVariable UUID id,
            @PathVariable UUID offerId,
            @AuthenticationPrincipal UserDetails principal) {

        Rider rider = getAuthenticatedRider(id, principal);

        DeliveryOffer offer = deliveryOfferService.acceptOffer(
                rider.getId(), offerId);

        return ResponseEntity.ok(
                new OfferResponse(
                        offer.getId(),
                        offer.getOrder().getId(),
                        offer.getStatus().name()
                )
        );
    }

    // Required hackathon endpoint: Get rider's pending offers
    @GetMapping("/{id}/offers")
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<OffersResponse> getOffers(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails principal) {

        Rider rider = getAuthenticatedRider(id, principal);

        List<OfferItem> offers =
                deliveryOfferService.getPendingOffers(rider.getId())
                        .stream()
                        .map(offer -> new OfferItem(
                                offer.getId(),
                                offer.getOrder().getId()
                        ))
                        .toList();

        return ResponseEntity.ok(new OffersResponse(offers));
    }

    public record StatusRequest(
            @NotNull OrderStatus status) {}

    public record OrderStatusResponse(
            UUID orderId,
            OrderStatus status) {}

    public record OfferResponse(
            @JsonProperty("offer_id") UUID offerId,
            @JsonProperty("order_id") UUID orderId,
            String status) {}

    public record OfferItem(
            @JsonProperty("offer_id") UUID offerId,
            @JsonProperty("order_id") UUID orderId) {}

    public record OffersResponse(
            List<OfferItem> offers) {}
}