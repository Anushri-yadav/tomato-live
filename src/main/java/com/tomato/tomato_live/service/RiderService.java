package com.tomato.tomato_live.service;

import com.tomato.tomato_live.entity.Rider;
import com.tomato.tomato_live.entity.User;
import com.tomato.tomato_live.enums.Role;
import com.tomato.tomato_live.exception.BadRequestException;
import com.tomato.tomato_live.exception.ResourceNotFoundException;
import com.tomato.tomato_live.repository.RiderRepository;
import com.tomato.tomato_live.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class RiderService {

    private final RiderRepository riderRepository;
    private final UserRepository userRepository;

    public RiderService(
            RiderRepository riderRepository,
            UserRepository userRepository) {
        this.riderRepository = riderRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Rider createRider(UUID userId, Integer capacity) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        if (user.getRole() != Role.RIDER) {
            throw new BadRequestException(
                    "User does not have RIDER role");
        }

        if (riderRepository.findByUser_Id(userId).isPresent()) {
            throw new BadRequestException(
                    "Rider profile already exists");
        }

        if (capacity == null || capacity <= 0) {
            throw new BadRequestException(
                    "Rider capacity must be greater than zero");
        }

        Rider rider = new Rider();
        rider.setUser(user);
        rider.setCapacity(capacity);
        rider.setCurrentLoad(0);
        rider.setOnline(false);

        return riderRepository.save(rider);
    }

    @Transactional(readOnly = true)
    public Rider getRiderById(UUID riderId) {
        return riderRepository.findById(riderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Rider not found"));
    }

    @Transactional(readOnly = true)
    public Rider getRiderByUserId(UUID userId) {
        return riderRepository.findByUser_Id(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Rider profile not found"));
    }

    @Transactional
    public Rider updateAvailability(UUID riderId, Boolean online) {

        if (online == null) {
            throw new BadRequestException(
                    "Availability status cannot be null");
        }

        Rider rider = getRiderById(riderId);
        rider.setOnline(online);

        return riderRepository.save(rider);
    }

    @Transactional
    public Rider updateLocation(
            UUID riderId,
            Double latitude,
            Double longitude) {

        if (latitude == null || latitude < -90 || latitude > 90) {
            throw new BadRequestException("Invalid latitude");
        }

        if (longitude == null || longitude < -180 || longitude > 180) {
            throw new BadRequestException("Invalid longitude");
        }

        Rider rider = getRiderById(riderId);

        rider.setLatitude(latitude);
        rider.setLongitude(longitude);
        rider.setLastLocationAt(LocalDateTime.now());

        return riderRepository.save(rider);
    }

    @Transactional(readOnly = true)
    public boolean hasAvailableCapacity(UUID riderId) {

        Rider rider = getRiderById(riderId);

        return Boolean.TRUE.equals(rider.getOnline())
                && rider.getCurrentLoad() < rider.getCapacity();
    }
}