package com.tomato.tomato_live.repository;

import com.tomato.tomato_live.entity.Rider;
import com.tomato.tomato_live.entity.User;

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
public interface RiderRepository extends JpaRepository<Rider, UUID> {

    Optional<Rider> findByUser(User user);

    Optional<Rider> findByUser_Id(UUID userId);

    // Fetch only candidate data, not managed Rider entities.
    @Query("""
            SELECT r.id AS id,
                   r.latitude AS latitude,
                   r.longitude AS longitude
            FROM Rider r
            WHERE r.online = true
              AND r.currentLoad < r.capacity
              AND r.latitude IS NOT NULL
              AND r.longitude IS NOT NULL
              AND r.lastLocationAt > :cutoff
            """)
    List<RiderCandidate> findEligibleCandidates(
            @Param("cutoff") LocalDateTime cutoff
    );

    // Lock the actual rider row before changing its capacity.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Rider r WHERE r.id = :riderId")
    Optional<Rider> findByIdForUpdate(
            @Param("riderId") UUID riderId
    );

    interface RiderCandidate {
        UUID getId();

        Double getLatitude();

        Double getLongitude();
    }
}