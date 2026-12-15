package com.ecoev.service;

import com.ecoev.dto.VehicleRequest;
import com.ecoev.dto.VehicleResponse;
import com.ecoev.entity.User;
import com.ecoev.entity.Vehicle;
import com.ecoev.exception.DuplicateResourceException;
import com.ecoev.exception.ResourceNotFoundException;
import com.ecoev.repository.UserRepository;
import com.ecoev.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * Business logic for EV vehicle registration, retrieval, updates, default selection, and soft deletion.
 */
@Service
@RequiredArgsConstructor
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final UserRepository userRepository;

    @Transactional
    public VehicleResponse createVehicle(Long authenticatedUserId, VehicleRequest request) {
        User user = findUserById(authenticatedUserId);
        String normalizedReg = normalizeRegistrationNumber(request.getRegistrationNumber());

        if (vehicleRepository.existsByRegistrationNumberIgnoreCase(normalizedReg)) {
            throw new DuplicateResourceException(
                    "Vehicle with registration number already exists: " + normalizedReg
            );
        }

        boolean hasActiveVehicles = vehicleRepository.existsByUserIdAndActiveTrue(user.getId());
        boolean shouldBeDefault = !hasActiveVehicles || Boolean.TRUE.equals(request.getIsDefault());

        if (shouldBeDefault && hasActiveVehicles) {
            clearDefaultVehicles(user.getId(), null);
        }

        Vehicle vehicle = Vehicle.builder()
                .user(user)
                .make(request.getMake().trim())
                .model(request.getModel().trim())
                .registrationNumber(normalizedReg)
                .year(request.getYear())
                .batteryCapacityKwh(request.getBatteryCapacityKwh())
                .connectorType(request.getConnectorType())
                .isDefault(shouldBeDefault)
                .active(true)
                .build();

        Vehicle savedVehicle = vehicleRepository.save(vehicle);
        return VehicleResponse.fromEntity(savedVehicle);
    }

    @Transactional(readOnly = true)
    public List<VehicleResponse> getMyVehicles(Long authenticatedUserId) {
        return vehicleRepository.findByUserIdAndActiveTrueOrderByIsDefaultDescCreatedAtDesc(authenticatedUserId)
                .stream()
                .map(VehicleResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public VehicleResponse getVehicleById(Long authenticatedUserId, Long vehicleId) {
        Vehicle vehicle = findActiveVehicleOwnedBy(vehicleId, authenticatedUserId);
        return VehicleResponse.fromEntity(vehicle);
    }

    @Transactional
    public VehicleResponse updateVehicle(Long authenticatedUserId, Long vehicleId, VehicleRequest request) {
        Vehicle vehicle = findActiveVehicleOwnedBy(vehicleId, authenticatedUserId);

        String normalizedReg = normalizeRegistrationNumber(request.getRegistrationNumber());
        if (vehicleRepository.existsByRegistrationNumberIgnoreCaseAndIdNot(normalizedReg, vehicleId)) {
            throw new DuplicateResourceException(
                    "Vehicle with registration number already exists: " + normalizedReg
            );
        }

        vehicle.setMake(request.getMake().trim());
        vehicle.setModel(request.getModel().trim());
        vehicle.setRegistrationNumber(normalizedReg);
        vehicle.setYear(request.getYear());
        vehicle.setBatteryCapacityKwh(request.getBatteryCapacityKwh());
        vehicle.setConnectorType(request.getConnectorType());

        if (Boolean.TRUE.equals(request.getIsDefault())) {
            clearDefaultVehicles(authenticatedUserId, vehicleId);
            vehicle.setIsDefault(true);
        } else if (Boolean.FALSE.equals(request.getIsDefault()) && Boolean.TRUE.equals(vehicle.getIsDefault())) {
            vehicleRepository.findFirstByUserIdAndActiveTrueAndIdNotOrderByCreatedAtDesc(authenticatedUserId, vehicleId)
                    .ifPresent(replacement -> {
                        vehicle.setIsDefault(false);
                        replacement.setIsDefault(true);
                        vehicleRepository.save(replacement);
                    });
        }

        Vehicle updatedVehicle = vehicleRepository.save(vehicle);
        return VehicleResponse.fromEntity(updatedVehicle);
    }

    @Transactional
    public VehicleResponse setDefaultVehicle(Long authenticatedUserId, Long vehicleId) {
        Vehicle vehicle = findActiveVehicleOwnedBy(vehicleId, authenticatedUserId);

        clearDefaultVehicles(authenticatedUserId, vehicleId);
        vehicle.setIsDefault(true);

        Vehicle savedVehicle = vehicleRepository.save(vehicle);
        return VehicleResponse.fromEntity(savedVehicle);
    }

    @Transactional
    public void deleteVehicle(Long authenticatedUserId, Long vehicleId) {
        Vehicle vehicle = findActiveVehicleOwnedBy(vehicleId, authenticatedUserId);

        boolean wasDefault = Boolean.TRUE.equals(vehicle.getIsDefault());
        vehicle.setActive(false);
        vehicle.setIsDefault(false);
        vehicleRepository.save(vehicle);

        if (wasDefault) {
            vehicleRepository.findFirstByUserIdAndActiveTrueAndIdNotOrderByCreatedAtDesc(authenticatedUserId, vehicleId)
                    .ifPresent(nextDefault -> {
                        nextDefault.setIsDefault(true);
                        vehicleRepository.save(nextDefault);
                    });
        }
    }

    @Transactional(readOnly = true)
    public List<VehicleResponse> getAllVehiclesForAdmin() {
        return vehicleRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(VehicleResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public VehicleResponse getVehicleByIdForAdmin(Long vehicleId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found with id: " + vehicleId));
        return VehicleResponse.fromEntity(vehicle);
    }

    private User findUserById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
    }

    private Vehicle findActiveVehicleOwnedBy(Long vehicleId, Long userId) {
        return vehicleRepository.findByIdAndUserIdAndActiveTrue(vehicleId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found with id: " + vehicleId));
    }

    private void clearDefaultVehicles(Long userId, Long excludeVehicleId) {
        List<Vehicle> currentDefaults = vehicleRepository.findByUserIdAndActiveTrueAndIsDefaultTrue(userId);
        for (Vehicle existing : currentDefaults) {
            if (excludeVehicleId == null || !existing.getId().equals(excludeVehicleId)) {
                existing.setIsDefault(false);
            }
        }
        if (!currentDefaults.isEmpty()) {
            vehicleRepository.saveAll(currentDefaults);
        }
    }

    private String normalizeRegistrationNumber(String registrationNumber) {
        return registrationNumber.trim().toUpperCase(Locale.ROOT);
    }
}
