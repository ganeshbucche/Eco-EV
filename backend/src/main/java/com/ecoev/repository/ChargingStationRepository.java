package com.ecoev.repository;

import com.ecoev.entity.ChargingStation;
import com.ecoev.entity.ConnectorType;
import com.ecoev.entity.StationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Repository for {@link ChargingStation} persistence and search queries.
 */
public interface ChargingStationRepository extends JpaRepository<ChargingStation, Long> {

    List<ChargingStation> findAllByOrderByCreatedAtDesc();

    List<ChargingStation> findByStatusOrderByCreatedAtDesc(StationStatus status);

    Optional<ChargingStation> findByIdAndStatus(Long id, StationStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM ChargingStation s WHERE s.id = :id")
    Optional<ChargingStation> findByIdForUpdate(@Param("id") Long id);

    List<ChargingStation> findByStatusAndCityContainingIgnoreCaseOrderByCreatedAtDesc(
            StationStatus status,
            String city
    );

    @Query("SELECT DISTINCT s FROM ChargingStation s JOIN s.connectorTypes c "
            + "WHERE s.status = :status AND c = :connectorType "
            + "ORDER BY s.createdAt DESC")
    List<ChargingStation> findByStatusAndConnectorType(
            @Param("status") StationStatus status,
            @Param("connectorType") ConnectorType connectorType
    );

    @Query("SELECT DISTINCT s FROM ChargingStation s JOIN s.connectorTypes c "
            + "WHERE s.status = :status "
            + "AND LOWER(s.city) LIKE LOWER(CONCAT('%', :city, '%')) "
            + "AND c = :connectorType "
            + "ORDER BY s.createdAt DESC")
    List<ChargingStation> findByStatusAndCityAndConnectorType(
            @Param("status") StationStatus status,
            @Param("city") String city,
            @Param("connectorType") ConnectorType connectorType
    );
}
