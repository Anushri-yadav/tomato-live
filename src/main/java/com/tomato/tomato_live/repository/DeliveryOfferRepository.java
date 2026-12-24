package com.tomato.tomato_live.repository;

import com.tomato.tomato_live.entity.DeliveryOffer;
import com.tomato.tomato_live.enums.OfferStatus;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DeliveryOfferRepository
        extends JpaRepository<DeliveryOffer, UUID> {

    List<DeliveryOffer> findByRider_IdAndStatus(
            UUID riderId,
            OfferStatus status
    );

    Optional<DeliveryOffer> findByIdAndRider_Id(
            UUID offerId,
            UUID riderId
    );

    List<DeliveryOffer> findByOrder_IdAndStatus(
            UUID orderId,
            OfferStatus status
    );

    // Lock an offer during rider response processing.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM DeliveryOffer o WHERE o.id = :offerId")
    Optional<DeliveryOffer> findByIdForUpdate(
            @Param("offerId") UUID offerId
    );
    List<DeliveryOffer> findByStatusAndExpiresAtBefore(
            OfferStatus status,
            LocalDateTime time
    );
}