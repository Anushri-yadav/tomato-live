package com.tomato.tomato_live.repository;

import com.tomato.tomato_live.entity.Order;
import com.tomato.tomato_live.enums.OrderStatus;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID> {

    @EntityGraph(attributePaths = {"customer", "assignedRider"})
    Optional<Order> findWithTrackingById(UUID id);

    Optional<Order> findByCustomer_IdAndIdempotencyKey(
            UUID customerId,
            String idempotencyKey
    );

    // Fetch orders by status (used for automatic dispatch retries).
    List<Order> findByStatus(OrderStatus status);

    // Lock an order while processing its dispatch.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.id = :orderId")
    Optional<Order> findByIdForUpdate(@Param("orderId") UUID orderId);
}