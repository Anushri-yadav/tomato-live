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
import java.util.UUID;

@Service
public class OfferService {

    private final DeliveryOfferRepository offerRepository;
    private final OrderRepository orderRepository;
    private final RiderRepository riderRepository;

    public OfferService(
            DeliveryOfferRepository offerRepository,
            OrderRepository orderRepository,
            RiderRepository riderRepository) {

        this.offerRepository = offerRepository;
        this.orderRepository = orderRepository;
        this.riderRepository = riderRepository;
    }

    // Rider accepts an offer
    @Transactional
    public DeliveryOffer acceptOffer(UUID riderId, UUID offerId) {

        DeliveryOffer offer = offerRepository
                .findByIdForUpdate(offerId)
                .orElseThrow(() ->
                        new RuntimeException("Delivery offer not found"));

        // Verify that the offer belongs to this rider
        if (!offer.getRider().getId().equals(riderId)) {
            throw new RuntimeException(
                    "This offer does not belong to this rider");
        }

        // Prevent duplicate acceptance
        if (offer.getStatus() != OfferStatus.PENDING) {
            throw new RuntimeException(
                    "This offer is no longer pending");
        }

        LocalDateTime now = LocalDateTime.now();

        // Lock the order
        Order order = orderRepository
                .findByIdForUpdate(offer.getOrder().getId())
                .orElseThrow(() ->
                        new RuntimeException("Order not found"));

        // Lock the rider
        Rider rider = riderRepository
                .findByIdForUpdate(riderId)
                .orElseThrow(() ->
                        new RuntimeException("Rider not found"));

        // Check offer expiry
        if (!offer.getExpiresAt().isAfter(now)) {

            offer.setStatus(OfferStatus.EXPIRED);
            offer.setRespondedAt(now);

            releaseCapacity(rider);

            riderRepository.save(rider);

            return offerRepository.save(offer);
        }

        // Check whether order can still be assigned
        if (order.getStatus() != OrderStatus.READY) {

            offer.setStatus(OfferStatus.REJECTED);
            offer.setRespondedAt(now);

            releaseCapacity(rider);

            riderRepository.save(rider);

            return offerRepository.save(offer);
        }

        // A second rider must never be able to claim an already assigned order.
        if (order.getAssignedRider() != null) {
            offer.setStatus(OfferStatus.REJECTED);
            offer.setRespondedAt(now);
            releaseCapacity(rider);
            riderRepository.save(rider);
            return offerRepository.save(offer);
        }

        // Accept offer. The capacity slot was reserved during dispatch,
        // so it remains occupied until the delivery is completed/cancelled.
        offer.setStatus(OfferStatus.ACCEPTED);
        offer.setRespondedAt(now);

        order.setAssignedRider(rider);
        order.setStatus(OrderStatus.ASSIGNED);

        orderRepository.save(order);
        offerRepository.save(offer);

        return offer;
    }

    // Rider rejects an offer
    @Transactional
    public DeliveryOffer rejectOffer(UUID riderId, UUID offerId) {

        DeliveryOffer offer = offerRepository
                .findByIdForUpdate(offerId)
                .orElseThrow(() ->
                        new RuntimeException("Delivery offer not found"));

        if (!offer.getRider().getId().equals(riderId)) {
            throw new RuntimeException(
                    "This offer does not belong to this rider");
        }

        if (offer.getStatus() != OfferStatus.PENDING) {
            throw new RuntimeException(
                    "This offer is no longer pending");
        }

        // Lock rider before releasing reserved capacity
        Rider rider = riderRepository
                .findByIdForUpdate(riderId)
                .orElseThrow(() ->
                        new RuntimeException("Rider not found"));

        LocalDateTime now = LocalDateTime.now();

        // Determine whether offer has expired
        if (!offer.getExpiresAt().isAfter(now)) {
            offer.setStatus(OfferStatus.EXPIRED);
        } else {
            offer.setStatus(OfferStatus.REJECTED);
        }

        offer.setRespondedAt(now);

        // Release reserved capacity
        releaseCapacity(rider);

        riderRepository.save(rider);

        return offerRepository.save(offer);
    }

    // Release one reserved capacity slot
    private void releaseCapacity(Rider rider) {

        if (rider.getCurrentLoad() == null
                || rider.getCurrentLoad() <= 0) {

            throw new IllegalStateException(
                    "Invalid rider capacity reservation");
        }

        rider.setCurrentLoad(rider.getCurrentLoad() - 1);
    }
}