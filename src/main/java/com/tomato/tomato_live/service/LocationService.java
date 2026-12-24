package com.tomato.tomato_live.service;

import com.tomato.tomato_live.entity.Rider;
import com.tomato.tomato_live.repository.RiderRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class LocationService {

    private final RiderRepository riderRepository;

    public LocationService(RiderRepository riderRepository) {
        this.riderRepository = riderRepository;
    }

    // Update the rider's current GPS location
    @Transactional
    public Rider updateLocation(
            UUID riderId,
            Double latitude,
            Double longitude) {

        // Validate coordinates
        if (latitude == null || longitude == null) {
            throw new RuntimeException(
                    "Latitude and longitude are required");
        }

        if (latitude < -90 || latitude > 90) {
            throw new RuntimeException(
                    "Invalid latitude");
        }

        if (longitude < -180 || longitude > 180) {
            throw new RuntimeException(
                    "Invalid longitude");
        }

        // Find rider
        Rider rider = riderRepository.findById(riderId)
                .orElseThrow(() ->
                        new RuntimeException("Rider not found"));

        // Update location
        rider.setLatitude(latitude);
        rider.setLongitude(longitude);
        rider.setLastLocationAt(LocalDateTime.now());

        // Rider is active after sending a location update
        rider.setOnline(true);

        return riderRepository.save(rider);
    }

    // Get the rider's latest location
    public Rider getRiderLocation(UUID riderId) {

        Rider rider = riderRepository.findById(riderId)
                .orElseThrow(() ->
                        new RuntimeException("Rider not found"));

        if (rider.getLatitude() == null ||
                rider.getLongitude() == null) {

            throw new RuntimeException(
                    "Rider location is not available");
        }

        return rider;
    }
}