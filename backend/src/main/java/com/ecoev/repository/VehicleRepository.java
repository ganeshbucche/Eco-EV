package com.ecoev.repository;

import com.ecoev.entity.Vehicle;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Repository for {@link Vehicle} persistence operations.
 */
public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    List<Vehicle> findByUserIdAndActiveTrueOrderByIsDefaultDescCreatedAtDesc(Long userId);

    List<Vehicle> findByUserIdAndActiveTrueAndIsDefaultTrue(Long userId);

    List<Vehicle> findAllByOrderByCreatedAtDesc();

    Optional<Vehicle> findByIdAndActiveTrue(Long id);

    Optional<Vehicle> findByIdAndUserIdAndActiveTrue(Long id, Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM Vehicle v WHERE v.id = :id AND v.user.id = :userId AND v.active = true")
    Optional<Vehicle> findByIdAndUserIdAndActiveTrueForUpdate(
            @Param("id") Long id,
            @Param("userId") Long userId
    );

    Optional<Vehicle> findFirstByUserIdAndActiveTrueAndIdNotOrderByCreatedAtDesc(Long userId, Long excludedId);

    boolean existsByUserIdAndActiveTrue(Long userId);

    boolean existsByRegistrationNumberIgnoreCase(String registrationNumber);

    boolean existsByRegistrationNumberIgnoreCaseAndIdNot(String registrationNumber, Long id);
}
