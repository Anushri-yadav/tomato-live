package com.tomato.tomato_live.controller;

import com.tomato.tomato_live.entity.Rider;
import com.tomato.tomato_live.service.RiderLocationService;
import com.tomato.tomato_live.entity.User;
import com.tomato.tomato_live.exception.ResourceNotFoundException;
import com.tomato.tomato_live.repository.RiderRepository;
import com.tomato.tomato_live.repository.UserRepository;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/riders")
public class RiderLocationController {

    private final RiderLocationService riderLocationService;
    private final RiderRepository riderRepository;
    private final UserRepository userRepository;

    public RiderLocationController(
            RiderLocationService riderLocationService,
            RiderRepository riderRepository,
            UserRepository userRepository) {
        this.riderLocationService = riderLocationService;
        this.riderRepository = riderRepository;
        this.userRepository = userRepository;
    }

    @PostMapping("/{id}/location")
    public ResponseEntity<LocationResponse> updateLocation(
            @PathVariable UUID id,
            @Valid @RequestBody LocationRequest request,
            @AuthenticationPrincipal UserDetails principal) {

        User user = userRepository.findByEmail(principal.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        UUID authenticatedRiderId = riderRepository.findByUser_Id(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Rider profile not found"))
                .getId();
        if (!authenticatedRiderId.equals(id)) {
            throw new IllegalArgumentException("You can only update your own rider location");
        }

        Rider rider = riderLocationService.updateLocation(
                id,
                request.latitude(),
                request.longitude()
        );

        return ResponseEntity.ok(
                new LocationResponse(
                        rider.getId(),
                        rider.getLatitude(),
                        rider.getLongitude(),
                        rider.getLastLocationAt()
                )
        );
    }

    public record LocationRequest(
            @NotNull
            @DecimalMin("-90.0")
            @DecimalMax("90.0")
            Double latitude,

            @NotNull
            @DecimalMin("-180.0")
            @DecimalMax("180.0")
            Double longitude
    ) {}

    public record LocationResponse(
            UUID riderId,
            Double latitude,
            Double longitude,
            java.time.LocalDateTime lastLocationAt
    ) {}
}