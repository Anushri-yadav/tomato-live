package com.tomato.tomato_live.service;

import com.tomato.tomato_live.entity.Rider;
import com.tomato.tomato_live.repository.RiderRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class RiderLocationService {

    private final RiderRepository riderRepository;

    public RiderLocationService(RiderRepository riderRepository) {
        this.riderRepository = riderRepository;
    }

    @Transactional
    public Rider updateLocation(
            UUID riderId,
            Double latitude,
            Double longitude) {

        // Validate coordinates
        if (latitude == null || longitude == null) {
            throw new IllegalArgumentException(
                    "Latitude and longitude are required");
        }

        if (!Double.isFinite(latitude)
                || !Double.isFinite(longitude)
                || latitude < -90
                || latitude > 90
                || longitude < -180
                || longitude > 180) {

            throw new IllegalArgumentException(
                    "Invalid GPS coordinates");
        }

        // Lock rider record
        Rider rider = riderRepository
                .findByIdForUpdate(riderId)
                .orElseThrow(() ->
                        new RuntimeException("Rider not found"));

        // Update GPS location
        rider.setLatitude(latitude);
        rider.setLongitude(longitude);

        // Update latest location timestamp
        rider.setLastLocationAt(LocalDateTime.now());

        return riderRepository.save(rider);
    }
}