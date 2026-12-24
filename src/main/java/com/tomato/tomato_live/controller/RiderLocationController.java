package com.tomato.tomato_live.controller;

import com.tomato.tomato_live.entity.Rider;
import com.tomato.tomato_live.service.RiderLocationService;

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

    public RiderLocationController(
            RiderLocationService riderLocationService) {
        this.riderLocationService = riderLocationService;
    }

    @PostMapping("/{id}/location")
    public ResponseEntity<LocationResponse> updateLocation(
            @PathVariable UUID id,
            @Valid @RequestBody LocationRequest request) {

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