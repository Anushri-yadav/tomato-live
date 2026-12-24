package com.tomato.tomato_live.service;

import com.tomato.tomato_live.entity.Rider;
import com.tomato.tomato_live.entity.User;
import com.tomato.tomato_live.enums.Role;
import com.tomato.tomato_live.repository.RiderRepository;
import com.tomato.tomato_live.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    // Register a user as a rider
    @Transactional
    public Rider createRider(UUID userId, Integer capacity) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        // Only RIDER role users can become riders
        if (user.getRole() != Role.RIDER) {
            throw new RuntimeException(
                    "User does not have RIDER role");
        }

        // Prevent duplicate rider profiles
        if (riderRepository.findByUser_Id(userId).isPresent()) {
            throw new RuntimeException(
                    "Rider profile already exists");
        }

        // Validate capacity
        if (capacity == null || capacity <= 0) {
            throw new RuntimeException(
                    "Rider capacity must be greater than zero");
        }

        Rider rider = new Rider();

        rider.setUser(user);
        rider.setCapacity(capacity);
        rider.setCurrentLoad(0);
        rider.setOnline(false);

        return riderRepository.save(rider);
    }

    // Get rider using rider ID
    public Rider getRiderById(UUID riderId) {

        return riderRepository.findById(riderId)
                .orElseThrow(() ->
                        new RuntimeException("Rider not found"));
    }

    // Get rider using user ID
    public Rider getRiderByUserId(UUID userId) {

        return riderRepository.findByUser_Id(userId)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Rider profile not found"));
    }

    // Change rider availability
    @Transactional
    public Rider updateAvailability(
            UUID riderId,
            Boolean online) {

        if (online == null) {
            throw new RuntimeException(
                    "Availability status cannot be null");
        }

        Rider rider = getRiderById(riderId);

        rider.setOnline(online);

        return riderRepository.save(rider);
    }

    // Check whether rider has available capacity
    public boolean hasAvailableCapacity(UUID riderId) {

        Rider rider = getRiderById(riderId);

        return rider.getOnline()
                && rider.getCurrentLoad() < rider.getCapacity();
    }
}