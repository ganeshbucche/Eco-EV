package com.ecoev.repository;

import com.ecoev.entity.ChargingSession;
import com.ecoev.entity.SessionStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Repository for {@link ChargingSession} persistence and concurrency-safe lookup operations.
 */
public interface ChargingSessionRepository extends JpaRepository<ChargingSession, Long> {

    @EntityGraph(attributePaths = {"user", "vehicle", "chargingStation"})
    List<ChargingSession> findByUserIdOrderByStartedAtDesc(Long userId);

    @EntityGraph(attributePaths = {"user", "vehicle", "chargingStation"})
    List<ChargingSession> findByUserIdAndStatusOrderByStartedAtDesc(Long userId, SessionStatus status);

    @EntityGraph(attributePaths = {"user", "vehicle", "chargingStation"})
    Optional<ChargingSession> findByIdAndUserId(Long id, Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT cs FROM ChargingSession cs WHERE cs.id = :id AND cs.user.id = :userId")
    Optional<ChargingSession> findByIdAndUserIdForUpdate(
            @Param("id") Long id,
            @Param("userId") Long userId
    );

    boolean existsByVehicleIdAndStatus(Long vehicleId, SessionStatus status);

    @EntityGraph(attributePaths = {"user", "vehicle", "chargingStation"})
    List<ChargingSession> findAllByOrderByStartedAtDesc();
}
