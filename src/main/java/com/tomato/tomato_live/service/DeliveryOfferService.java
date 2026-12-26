package com.tomato.tomato_live.service;

import com.tomato.tomato_live.entity.DeliveryOffer;
import com.tomato.tomato_live.entity.Order;
import com.tomato.tomato_live.entity.Rider;
import com.tomato.tomato_live.enums.OfferStatus;
import com.tomato.tomato_live.enums.OrderStatus;
import com.tomato.tomato_live.exception.BadRequestException;
import com.tomato.tomato_live.exception.ResourceNotFoundException;
import com.tomato.tomato_live.repository.DeliveryOfferRepository;
import com.tomato.tomato_live.repository.OrderRepository;
import com.tomato.tomato_live.repository.RiderRepository;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class DeliveryOfferService {

    private final DeliveryOfferRepository offerRepository;
    private final OrderRepository orderRepository;
    private final RiderRepository riderRepository;

    public DeliveryOfferService(
            DeliveryOfferRepository offerRepository,
            OrderRepository orderRepository,
            RiderRepository riderRepository) {
        this.offerRepository = offerRepository;
        this.orderRepository = orderRepository;
        this.riderRepository = riderRepository;
    }

    // Rider accepts an offer.
    @Transactional(noRollbackFor = BadRequestException.class)
    public DeliveryOffer acceptOffer(UUID riderId, UUID offerId) {

        DeliveryOffer offer = offerRepository.findByIdForUpdate(offerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Delivery offer not found"));

        if (!offer.getRider().getId().equals(riderId)) {
            throw new BadRequestException("This offer does not belong to this rider");
        }

        if (offer.getStatus() != OfferStatus.PENDING) {
            throw new BadRequestException("Offer is no longer pending");
        }

        // Handle expired offers.
        if (offer.getExpiresAt().isBefore(LocalDateTime.now())) {

            offer.setStatus(OfferStatus.EXPIRED);
            offer.setRespondedAt(LocalDateTime.now());
            offerRepository.save(offer);

            releaseRiderCapacity(riderId);

            throw new BadRequestException("Offer has expired");
        }

        Order order = orderRepository.findByIdForUpdate(
                offer.getOrder().getId()
        ).orElseThrow(() ->
                new ResourceNotFoundException("Order not found"));

        if (order.getStatus() != OrderStatus.READY) {
            throw new BadRequestException("Order is not ready for assignment");
        }

        if (order.getAssignedRider() != null) {
            throw new BadRequestException("Order is already assigned");
        }

        Rider rider = riderRepository.findByIdForUpdate(riderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Rider not found"));

        // Capacity was already reserved by DispatchService.
        // Do not increment currentLoad again.
        if (rider.getCurrentLoad() <= 0) {
            throw new BadRequestException("Rider capacity reservation is missing");
        }

        offer.setStatus(OfferStatus.ACCEPTED);
        offer.setRespondedAt(LocalDateTime.now());

        order.setAssignedRider(rider);
        order.setStatus(OrderStatus.ASSIGNED);

        offerRepository.save(offer);
        orderRepository.save(order);

        // Reject other pending offers for this order
        // and release their reserved rider capacity.
        List<DeliveryOffer> otherOffers =
                offerRepository.findByOrder_IdAndStatus(
                        order.getId(),
                        OfferStatus.PENDING
                );

        for (DeliveryOffer otherOffer : otherOffers) {

            if (otherOffer.getId().equals(offerId)) {
                continue;
            }

            DeliveryOffer lockedOffer =
                    offerRepository.findByIdForUpdate(otherOffer.getId())
                            .orElse(null);

            if (lockedOffer == null ||
                    lockedOffer.getStatus() != OfferStatus.PENDING) {
                continue;
            }

            lockedOffer.setStatus(OfferStatus.REJECTED);
            lockedOffer.setRespondedAt(LocalDateTime.now());

            releaseRiderCapacity(lockedOffer.getRider().getId());

            offerRepository.save(lockedOffer);
        }

        return offer;
    }

    // Get pending offers belonging to a rider.
    @Transactional(readOnly = true)
    public List<DeliveryOffer> getPendingOffers(UUID riderId) {

        return offerRepository.findByRider_IdAndStatus(
                riderId,
                OfferStatus.PENDING
        );
    }

    // Release a rider's reserved capacity.
    private void releaseRiderCapacity(UUID riderId) {

        Rider rider = riderRepository.findByIdForUpdate(riderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Rider not found"));

        if (rider.getCurrentLoad() > 0) {
            rider.setCurrentLoad(rider.getCurrentLoad() - 1);
            riderRepository.save(rider);
        }
    }

    // Expire offers whose 30-second response window has passed.
    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void expireOffers() {

        List<DeliveryOffer> expiredOffers =
                offerRepository.findByStatusAndExpiresAtBefore(
                        OfferStatus.PENDING,
                        LocalDateTime.now()
                );

        for (DeliveryOffer expiredOffer : expiredOffers) {

            DeliveryOffer offer =
                    offerRepository.findByIdForUpdate(expiredOffer.getId())
                            .orElse(null);

            if (offer == null ||
                    offer.getStatus() != OfferStatus.PENDING ||
                    !offer.getExpiresAt().isBefore(LocalDateTime.now())) {
                continue;
            }

            offer.setStatus(OfferStatus.EXPIRED);
            offer.setRespondedAt(LocalDateTime.now());

            releaseRiderCapacity(offer.getRider().getId());

            offerRepository.save(offer);
        }
    }
}