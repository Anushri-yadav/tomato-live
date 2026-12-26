package com.tomato.tomato_live.service;

import com.tomato.tomato_live.entity.DeliveryOffer;
import com.tomato.tomato_live.entity.Order;
import com.tomato.tomato_live.entity.Rider;
import com.tomato.tomato_live.enums.OfferStatus;
import com.tomato.tomato_live.enums.OrderStatus;
import com.tomato.tomato_live.repository.DeliveryOfferRepository;
import com.tomato.tomato_live.repository.OrderRepository;
import com.tomato.tomato_live.repository.RiderRepository;
import com.tomato.tomato_live.event.OrderReadyEvent;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class OfferExpiryService {

    private final DeliveryOfferRepository offerRepository;
    private final RiderRepository riderRepository;
    private final OrderRepository orderRepository;
    private final ApplicationEventPublisher eventPublisher;

    public OfferExpiryService(
            DeliveryOfferRepository offerRepository,
            RiderRepository riderRepository,
            OrderRepository orderRepository,
            ApplicationEventPublisher eventPublisher) {

        this.offerRepository = offerRepository;
        this.riderRepository = riderRepository;
        this.orderRepository = orderRepository;
        this.eventPublisher = eventPublisher;
    }

    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void expireOffers() {

        // Prevent publishing duplicate retry events in one scheduler run.
        Set<UUID> retriedOrderIds = new HashSet<>();

        // STEP 1: Find and expire old pending offers.
        List<DeliveryOffer> expiredOffers =
                offerRepository.findByStatusAndExpiresAtBefore(
                        OfferStatus.PENDING,
                        LocalDateTime.now()
                );

        for (DeliveryOffer candidate : expiredOffers) {

            ExpiredOrder expiredOrder =
                    expireSingleOffer(candidate.getId());

            if (expiredOrder == null) {
                continue;
            }

            eventPublisher.publishEvent(new OrderReadyEvent(
                    expiredOrder.orderId(),
                    expiredOrder.latitude(),
                    expiredOrder.longitude()
            ));

            retriedOrderIds.add(expiredOrder.orderId());
        }

        // STEP 2: Find READY orders that still need a rider offer.
        List<Order> readyOrders =
                orderRepository.findByStatus(OrderStatus.READY);

        for (Order order : readyOrders) {

            if (retriedOrderIds.contains(order.getId())) {
                continue;
            }

            if (order.getPickupLatitude() == null
                    || order.getPickupLongitude() == null) {
                continue;
            }

            // Do not dispatch again if a pending offer already exists.
            List<DeliveryOffer> pendingOffers =
                    offerRepository.findByOrder_IdAndStatus(
                            order.getId(),
                            OfferStatus.PENDING
                    );

            if (!pendingOffers.isEmpty()) {
                continue;
            }

            // Retry dispatch asynchronously after this transaction commits.
            eventPublisher.publishEvent(new OrderReadyEvent(
                    order.getId(),
                    order.getPickupLatitude(),
                    order.getPickupLongitude()
            ));
        }
    }

    @Transactional
    public ExpiredOrder expireSingleOffer(UUID offerId) {

        DeliveryOffer offer = offerRepository
                .findByIdForUpdate(offerId)
                .orElse(null);

        if (offer == null
                || offer.getStatus() != OfferStatus.PENDING
                || offer.getExpiresAt().isAfter(LocalDateTime.now())) {
            return null;
        }

        Order order = orderRepository
                .findById(offer.getOrder().getId())
                .orElse(null);

        if (order == null) {
            return null;
        }

        Rider rider = riderRepository
                .findByIdForUpdate(offer.getRider().getId())
                .orElse(null);

        if (rider == null) {
            return null;
        }

        LocalDateTime now = LocalDateTime.now();

        // Mark offer as expired.
        offer.setStatus(OfferStatus.EXPIRED);
        offer.setRespondedAt(now);

        // Release the rider's reserved capacity.
        if (rider.getCurrentLoad() != null
                && rider.getCurrentLoad() > 0) {

            rider.setCurrentLoad(rider.getCurrentLoad() - 1);
            riderRepository.save(rider);
        }

        offerRepository.save(offer);

        if (order.getStatus() != OrderStatus.READY) {
            return null;
        }

        if (order.getPickupLatitude() == null
                || order.getPickupLongitude() == null) {
            return null;
        }

        return new ExpiredOrder(
                order.getId(),
                order.getPickupLatitude(),
                order.getPickupLongitude()
        );
    }

    private record ExpiredOrder(
            UUID orderId,
            Double latitude,
            Double longitude
    ) {}
}