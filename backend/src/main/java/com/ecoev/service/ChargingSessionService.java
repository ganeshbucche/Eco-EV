package com.ecoev.service;

import com.ecoev.dto.ChargingSessionResponse;
import com.ecoev.dto.EndChargingSessionRequest;
import com.ecoev.dto.StartChargingSessionRequest;
import com.ecoev.entity.ChargingSession;
import com.ecoev.entity.ChargingStation;
import com.ecoev.entity.ConnectorType;
import com.ecoev.entity.SessionStatus;
import com.ecoev.entity.StationStatus;
import com.ecoev.entity.Vehicle;
import com.ecoev.exception.BadRequestException;
import com.ecoev.exception.ResourceConflictException;
import com.ecoev.exception.ResourceNotFoundException;
import com.ecoev.repository.ChargingSessionRepository;
import com.ecoev.repository.ChargingStationRepository;
import com.ecoev.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Business logic for starting, completing, cancelling, and querying EV charging sessions.
 */
@Service
@RequiredArgsConstructor
public class ChargingSessionService {

    private final ChargingSessionRepository chargingSessionRepository;
    private final VehicleRepository vehicleRepository;
    private final ChargingStationRepository chargingStationRepository;

    @Transactional
    public ChargingSessionResponse startSession(
            Long authenticatedUserId,
            StartChargingSessionRequest request) {

        Vehicle vehicle = vehicleRepository
                .findByIdAndUserIdAndActiveTrueForUpdate(request.getVehicleId(), authenticatedUserId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Vehicle not found with id: " + request.getVehicleId()
                ));

        if (chargingSessionRepository.existsByVehicleIdAndStatus(vehicle.getId(), SessionStatus.IN_PROGRESS)) {
            throw new ResourceConflictException(
                    "Vehicle already has an IN_PROGRESS charging session"
            );
        }

        ChargingStation station = chargingStationRepository.findByIdForUpdate(request.getStationId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Charging station not found with id: " + request.getStationId()
                ));

        if (station.getStatus() != StationStatus.ACTIVE) {
            throw new ResourceConflictException(
                    "Charging station is not active (status: " + station.getStatus() + ")"
            );
        }

        if (station.getAvailableConnectors() == null || station.getAvailableConnectors() <= 0) {
            throw new ResourceConflictException("No available connectors at charging station");
        }

        validateConnectorCompatibility(vehicle, station, request.getConnectorType());

        station.setAvailableConnectors(station.getAvailableConnectors() - 1);
        chargingStationRepository.save(station);

        BigDecimal priceSnapshot = station.getPricePerKwh() != null
                ? station.getPricePerKwh().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        ChargingSession session = ChargingSession.builder()
                .user(vehicle.getUser())
                .vehicle(vehicle)
                .chargingStation(station)
                .connectorType(request.getConnectorType())
                .status(SessionStatus.IN_PROGRESS)
                .startedAt(LocalDateTime.now())
                .pricePerKwh(priceSnapshot)
                .build();

        ChargingSession savedSession = chargingSessionRepository.save(session);
        return ChargingSessionResponse.fromEntity(savedSession);
    }

    @Transactional
    public ChargingSessionResponse endSession(
            Long authenticatedUserId,
            Long sessionId,
            EndChargingSessionRequest request) {

        if (request.getEnergyConsumedKwh() == null
                || request.getEnergyConsumedKwh().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Energy consumed must be greater than 0");
        }

        ChargingSession session = findInProgressSessionForUpdate(sessionId, authenticatedUserId);

        BigDecimal totalCost = request.getEnergyConsumedKwh()
                .multiply(session.getPricePerKwh())
                .setScale(2, RoundingMode.HALF_UP);

        session.setEnergyConsumedKwh(request.getEnergyConsumedKwh());
        session.setTotalCost(totalCost);
        session.setEndedAt(LocalDateTime.now());
        session.setStatus(SessionStatus.COMPLETED);

        releaseStationConnector(session.getChargingStation().getId());

        ChargingSession savedSession = chargingSessionRepository.save(session);
        return ChargingSessionResponse.fromEntity(savedSession);
    }

    @Transactional
    public ChargingSessionResponse cancelSession(Long authenticatedUserId, Long sessionId) {
        ChargingSession session = findInProgressSessionForUpdate(sessionId, authenticatedUserId);

        session.setEndedAt(LocalDateTime.now());
        session.setStatus(SessionStatus.CANCELLED);

        releaseStationConnector(session.getChargingStation().getId());

        ChargingSession savedSession = chargingSessionRepository.save(session);
        return ChargingSessionResponse.fromEntity(savedSession);
    }

    @Transactional(readOnly = true)
    public List<ChargingSessionResponse> getMySessions(Long authenticatedUserId) {
        return chargingSessionRepository.findByUserIdOrderByStartedAtDesc(authenticatedUserId)
                .stream()
                .map(ChargingSessionResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ChargingSessionResponse> getActiveSessions(Long authenticatedUserId) {
        return chargingSessionRepository
                .findByUserIdAndStatusOrderByStartedAtDesc(authenticatedUserId, SessionStatus.IN_PROGRESS)
                .stream()
                .map(ChargingSessionResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public ChargingSessionResponse getSessionById(Long authenticatedUserId, Long sessionId) {
        ChargingSession session = chargingSessionRepository.findByIdAndUserId(sessionId, authenticatedUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Charging session not found with id: " + sessionId));
        return ChargingSessionResponse.fromEntity(session);
    }

    @Transactional(readOnly = true)
    public List<ChargingSessionResponse> getAllSessionsForAdmin() {
        return chargingSessionRepository.findAllByOrderByStartedAtDesc()
                .stream()
                .map(ChargingSessionResponse::fromEntity)
                .toList();
    }

    private void validateConnectorCompatibility(
            Vehicle vehicle,
            ChargingStation station,
            ConnectorType requestedType) {
        if (vehicle.getConnectorType() != requestedType) {
            throw new BadRequestException(
                    "Connector type " + requestedType + " is not compatible with vehicle connector "
                            + vehicle.getConnectorType()
            );
        }
        if (station.getConnectorTypes() == null || !station.getConnectorTypes().contains(requestedType)) {
            throw new BadRequestException(
                    "Charging station does not support connector type: " + requestedType
            );
        }
    }

    private ChargingSession findInProgressSessionForUpdate(Long sessionId, Long authenticatedUserId) {
        ChargingSession session = chargingSessionRepository
                .findByIdAndUserIdForUpdate(sessionId, authenticatedUserId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Charging session not found with id: " + sessionId
                ));

        if (session.getStatus() != SessionStatus.IN_PROGRESS) {
            throw new ResourceConflictException(
                    "Charging session cannot be modified because it is already " + session.getStatus()
            );
        }
        return session;
    }

    private void releaseStationConnector(Long stationId) {
        ChargingStation station = chargingStationRepository.findByIdForUpdate(stationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Charging station not found with id: " + stationId
                ));

        if (station.getAvailableConnectors() < station.getTotalConnectors()) {
            station.setAvailableConnectors(station.getAvailableConnectors() + 1);
            chargingStationRepository.save(station);
        }
    }
}
