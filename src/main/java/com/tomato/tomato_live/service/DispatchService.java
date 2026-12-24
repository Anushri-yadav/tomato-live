package com.tomato.tomato_live.service;

import com.tomato.tomato_live.entity.DeliveryOffer;
import com.tomato.tomato_live.entity.Order;
import com.tomato.tomato_live.entity.Rider;
import com.tomato.tomato_live.enums.OfferStatus;
import com.tomato.tomato_live.enums.OrderStatus;
import com.tomato.tomato_live.repository.DeliveryOfferRepository;
import com.tomato.tomato_live.repository.OrderRepository;
import com.tomato.tomato_live.repository.RiderRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class DispatchService {

    private final OrderRepository orderRepository;
    private final RiderRepository riderRepository;
    private final DeliveryOfferRepository offerRepository;

    public DispatchService(
            OrderRepository orderRepository,
            RiderRepository riderRepository,
            DeliveryOfferRepository offerRepository) {

        this.orderRepository = orderRepository;
        this.riderRepository = riderRepository;
        this.offerRepository = offerRepository;
    }

    @Transactional
    public DeliveryOffer dispatchOrder(
            UUID orderId,
            Double pickupLatitude,
            Double pickupLongitude) {

        // Validate coordinates
        if (pickupLatitude == null || pickupLongitude == null) {
            throw new IllegalArgumentException(
                    "Pickup coordinates are required");
        }

        if (!Double.isFinite(pickupLatitude)
                || !Double.isFinite(pickupLongitude)
                || pickupLatitude < -90
                || pickupLatitude > 90
                || pickupLongitude < -180
                || pickupLongitude > 180) {

            throw new IllegalArgumentException(
                    "Invalid pickup coordinates");
        }

        // Lock order to prevent concurrent dispatch
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() ->
                        new RuntimeException("Order not found"));

        if (order.getStatus() != OrderStatus.READY) {
            throw new RuntimeException(
                    "Only READY orders can be dispatched");
        }

        // Check whether a pending offer already exists
        List<DeliveryOffer> existingOffers =
                offerRepository.findByOrder_IdAndStatus(
                        orderId,
                        OfferStatus.PENDING
                );

        if (!existingOffers.isEmpty()) {
            return existingOffers.get(0);
        }

        LocalDateTime now = LocalDateTime.now();

        // Find eligible riders
        List<Rider> availableRiders = riderRepository.findAll()
                .stream()
                .filter(rider ->
                        Boolean.TRUE.equals(rider.getOnline()))
                .filter(rider ->
                        rider.getCurrentLoad() != null
                                && rider.getCapacity() != null
                                && rider.getCurrentLoad()
                                < rider.getCapacity())
                .filter(rider ->
                        rider.getLatitude() != null
                                && rider.getLongitude() != null)
                .filter(rider ->
                        rider.getLastLocationAt() != null
                                && rider.getLastLocationAt()
                                .isAfter(now.minusSeconds(60)))
                .sorted(Comparator.comparingDouble(rider ->
                        calculateDistance(
                                pickupLatitude,
                                pickupLongitude,
                                rider.getLatitude(),
                                rider.getLongitude()
                        )))
                .toList();

        if (availableRiders.isEmpty()) {
            throw new RuntimeException(
                    "No available riders found");
        }

        // Lock and recheck each candidate
        for (Rider candidate : availableRiders) {

            Rider rider = riderRepository
                    .findByIdForUpdate(candidate.getId())
                    .orElse(null);

            if (rider == null) {
                continue;
            }

            // Recheck availability after acquiring the lock
            if (!Boolean.TRUE.equals(rider.getOnline())) {
                continue;
            }

            if (rider.getCurrentLoad() == null
                    || rider.getCapacity() == null
                    || rider.getCurrentLoad() >= rider.getCapacity()) {
                continue;
            }

            if (rider.getLatitude() == null
                    || rider.getLongitude() == null
                    || rider.getLastLocationAt() == null
                    || !rider.getLastLocationAt()
                    .isAfter(now.minusSeconds(60))) {
                continue;
            }

            // Reserve rider capacity for this pending offer
            rider.setCurrentLoad(rider.getCurrentLoad() + 1);

            riderRepository.save(rider);

            // Create delivery offer
            DeliveryOffer offer = new DeliveryOffer();

            offer.setOrder(order);
            offer.setRider(rider);
            offer.setStatus(OfferStatus.PENDING);

            // @PrePersist automatically sets timestamps
            return offerRepository.save(offer);
        }

        throw new RuntimeException(
                "No rider available after checking capacity");
    }

    // Haversine distance calculation in kilometres
    private double calculateDistance(
            double lat1,
            double lon1,
            double lat2,
            double lon2) {

        final double EARTH_RADIUS = 6371.0;

        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);

        double a =
                Math.sin(latDistance / 2)
                        * Math.sin(latDistance / 2)
                        + Math.cos(Math.toRadians(lat1))
                        * Math.cos(Math.toRadians(lat2))
                        * Math.sin(lonDistance / 2)
                        * Math.sin(lonDistance / 2);

        double c = 2 * Math.atan2(
                Math.sqrt(a),
                Math.sqrt(1 - a)
        );

        return EARTH_RADIUS * c;
    }
}