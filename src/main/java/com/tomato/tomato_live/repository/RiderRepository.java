package com.tomato.tomato_live.repository;

import com.tomato.tomato_live.entity.Rider;
import com.tomato.tomato_live.entity.User;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface RiderRepository extends JpaRepository<Rider, UUID> {

    Optional<Rider> findByUser(User user);

    Optional<Rider> findByUser_Id(UUID userId);

    // Locks a rider's database row while assigning an order.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Rider r WHERE r.id = :riderId")
    Optional<Rider> findByIdForUpdate(@Param("riderId") UUID riderId);
}