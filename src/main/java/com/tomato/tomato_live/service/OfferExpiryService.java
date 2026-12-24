package com.tomato.tomato_live.service;

import com.tomato.tomato_live.entity.DeliveryOffer;
import com.tomato.tomato_live.entity.Order;
import com.tomato.tomato_live.entity.Rider;
import com.tomato.tomato_live.enums.OfferStatus;
import com.tomato.tomato_live.enums.OrderStatus;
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
public class OfferExpiryService {

    private final DeliveryOfferRepository offerRepository;
    private final RiderRepository riderRepository;
    private final OrderRepository orderRepository;
    private final DispatchService dispatchService;

    public OfferExpiryService(
            DeliveryOfferRepository offerRepository,
            RiderRepository riderRepository,
            OrderRepository orderRepository,
            DispatchService dispatchService) {

        this.offerRepository = offerRepository;
        this.riderRepository = riderRepository;
        this.orderRepository = orderRepository;
        this.dispatchService = dispatchService;
    }

    @Scheduled(fixedDelay = 5000)
    public void expireOffers() {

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

            try {
                dispatchService.dispatchOrder(
                        expiredOrder.orderId(),
                        expiredOrder.latitude(),
                        expiredOrder.longitude()
                );
            } catch (IllegalStateException exception) {
                System.out.println(
                        "No available rider for order: "
                                + expiredOrder.orderId()
                );
            }
        }
    }

    @Transactional
    public ExpiredOrder expireSingleOffer(UUID offerId) {

        DeliveryOffer offer = offerRepository
                .findByIdForUpdate(offerId)
                .orElse(null);

        if (offer == null ||
                offer.getStatus() != OfferStatus.PENDING ||
                offer.getExpiresAt().isAfter(LocalDateTime.now())) {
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

        offer.setStatus(OfferStatus.EXPIRED);
        offer.setRespondedAt(now);

        if (rider.getCurrentLoad() != null &&
                rider.getCurrentLoad() > 0) {

            rider.setCurrentLoad(rider.getCurrentLoad() - 1);
            riderRepository.save(rider);
        }

        offerRepository.save(offer);

        if (order.getStatus() != OrderStatus.READY) {
            return null;
        }

        if (order.getPickupLatitude() == null ||
                order.getPickupLongitude() == null) {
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