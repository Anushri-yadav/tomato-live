package com.tomato.tomato_live.controller;

import com.tomato.tomato_live.entity.DeliveryOffer;
import com.tomato.tomato_live.entity.Rider;
import com.tomato.tomato_live.entity.User;
import com.tomato.tomato_live.enums.OfferStatus;
import com.tomato.tomato_live.exception.ResourceNotFoundException;
import com.tomato.tomato_live.repository.DeliveryOfferRepository;
import com.tomato.tomato_live.repository.RiderRepository;
import com.tomato.tomato_live.repository.UserRepository;
import com.tomato.tomato_live.service.OfferService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/riders/me/offers")
@PreAuthorize("hasRole('RIDER')")
public class DeliveryOfferController {

    private final DeliveryOfferRepository offerRepository;
    private final RiderRepository riderRepository;
    private final UserRepository userRepository;
    private final OfferService offerService;

    public DeliveryOfferController(
            DeliveryOfferRepository offerRepository,
            RiderRepository riderRepository,
            UserRepository userRepository,
            OfferService offerService) {
        this.offerRepository = offerRepository;
        this.riderRepository = riderRepository;
        this.userRepository = userRepository;
        this.offerService = offerService;
    }

    @GetMapping
    public List<OfferResponse> getMyPendingOffers(
            @AuthenticationPrincipal UserDetails principal) {
        Rider rider = currentRider(principal);
        return offerRepository.findByRider_IdAndStatus(
                        rider.getId(), OfferStatus.PENDING)
                .stream()
                .map(OfferResponse::from)
                .toList();
    }

    @PostMapping("/{offerId}/accept")
    public ResponseEntity<OfferResponse> accept(
            @PathVariable UUID offerId,
            @AuthenticationPrincipal UserDetails principal) {
        Rider rider = currentRider(principal);
        return ResponseEntity.ok(
                OfferResponse.from(offerService.acceptOffer(rider.getId(), offerId)));
    }

    @PostMapping("/{offerId}/reject")
    public ResponseEntity<OfferResponse> reject(
            @PathVariable UUID offerId,
            @AuthenticationPrincipal UserDetails principal) {
        Rider rider = currentRider(principal);
        return ResponseEntity.ok(
                OfferResponse.from(offerService.rejectOffer(rider.getId(), offerId)));
    }

    private Rider currentRider(UserDetails principal) {
        User user = userRepository.findByEmail(principal.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return riderRepository.findByUser_Id(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Rider profile not found"));
    }

    public record OfferResponse(
            UUID offerId,
            UUID orderId,
            OfferStatus status,
            LocalDateTime createdAt,
            LocalDateTime expiresAt,
            LocalDateTime respondedAt) {
        static OfferResponse from(DeliveryOffer offer) {
            return new OfferResponse(
                    offer.getId(),
                    offer.getOrder().getId(),
                    offer.getStatus(),
                    offer.getCreatedAt(),
                    offer.getExpiresAt(),
                    offer.getRespondedAt());
        }
    }
}
