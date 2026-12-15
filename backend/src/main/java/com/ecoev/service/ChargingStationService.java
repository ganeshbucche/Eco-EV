package com.ecoev.service;

import com.ecoev.dto.ChargingStationRequest;
import com.ecoev.dto.ChargingStationResponse;
import com.ecoev.entity.ChargingStation;
import com.ecoev.entity.ConnectorType;
import com.ecoev.entity.StationStatus;
import com.ecoev.exception.BadRequestException;
import com.ecoev.exception.ResourceNotFoundException;
import com.ecoev.repository.ChargingStationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;

/**
 * Business logic for charging station discovery, search/filtering, and admin lifecycle management.
 */
@Service
@RequiredArgsConstructor
public class ChargingStationService {

    private final ChargingStationRepository chargingStationRepository;

    @Transactional
    public ChargingStationResponse createStation(ChargingStationRequest request) {
        validateConnectorBounds(request.getAvailableConnectors(), request.getTotalConnectors());

        ChargingStation station = new ChargingStation();
        applyRequest(station, request);
        station.setStatus(request.getStatus() != null ? request.getStatus() : StationStatus.ACTIVE);

        ChargingStation savedStation = chargingStationRepository.save(station);
        return ChargingStationResponse.fromEntity(savedStation);
    }

    @Transactional(readOnly = true)
    public List<ChargingStationResponse> getAllActiveStations() {
        return chargingStationRepository.findByStatusOrderByCreatedAtDesc(StationStatus.ACTIVE)
                .stream()
                .map(ChargingStationResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public ChargingStationResponse getActiveStationById(Long stationId) {
        ChargingStation station = chargingStationRepository.findByIdAndStatus(stationId, StationStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Charging station not found with id: " + stationId));
        return ChargingStationResponse.fromEntity(station);
    }

    @Transactional(readOnly = true)
    public List<ChargingStationResponse> searchActiveStationsByCity(String city, ConnectorType connectorType) {
        if (city == null || city.isBlank()) {
            throw new BadRequestException("City parameter must not be blank");
        }
        String trimmedCity = city.trim();
        List<ChargingStation> stations = (connectorType != null)
                ? chargingStationRepository.findByStatusAndCityAndConnectorType(
                        StationStatus.ACTIVE, trimmedCity, connectorType)
                : chargingStationRepository.findByStatusAndCityContainingIgnoreCaseOrderByCreatedAtDesc(
                        StationStatus.ACTIVE, trimmedCity);

        return stations.stream()
                .map(ChargingStationResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ChargingStationResponse> filterActiveStationsByConnectorType(
            ConnectorType connectorType,
            String city) {
        if (connectorType == null) {
            throw new BadRequestException("Connector type is required");
        }
        List<ChargingStation> stations = (city != null && !city.isBlank())
                ? chargingStationRepository.findByStatusAndCityAndConnectorType(
                        StationStatus.ACTIVE, city.trim(), connectorType)
                : chargingStationRepository.findByStatusAndConnectorType(
                        StationStatus.ACTIVE, connectorType);

        return stations.stream()
                .map(ChargingStationResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ChargingStationResponse> getAllStationsForAdmin(StationStatus status) {
        List<ChargingStation> stations = (status != null)
                ? chargingStationRepository.findByStatusOrderByCreatedAtDesc(status)
                : chargingStationRepository.findAllByOrderByCreatedAtDesc();

        return stations.stream()
                .map(ChargingStationResponse::fromEntity)
                .toList();
    }

    @Transactional
    public ChargingStationResponse updateStation(Long stationId, ChargingStationRequest request) {
        validateConnectorBounds(request.getAvailableConnectors(), request.getTotalConnectors());
        ChargingStation station = findStationOrThrow(stationId);

        applyRequest(station, request);
        if (request.getStatus() != null) {
            station.setStatus(request.getStatus());
        }

        ChargingStation updatedStation = chargingStationRepository.save(station);
        return ChargingStationResponse.fromEntity(updatedStation);
    }

    @Transactional
    public ChargingStationResponse updateAvailability(Long stationId, Integer availableConnectors) {
        ChargingStation station = findStationOrThrow(stationId);
        validateConnectorBounds(availableConnectors, station.getTotalConnectors());

        station.setAvailableConnectors(availableConnectors);
        ChargingStation savedStation = chargingStationRepository.save(station);
        return ChargingStationResponse.fromEntity(savedStation);
    }

    @Transactional
    public ChargingStationResponse updateStatus(Long stationId, StationStatus status) {
        ChargingStation station = findStationOrThrow(stationId);
        station.setStatus(status);

        ChargingStation savedStation = chargingStationRepository.save(station);
        return ChargingStationResponse.fromEntity(savedStation);
    }

    @Transactional
    public void deactivateStation(Long stationId) {
        ChargingStation station = findStationOrThrow(stationId);
        station.setStatus(StationStatus.INACTIVE);
        chargingStationRepository.save(station);
    }

    private ChargingStation findStationOrThrow(Long stationId) {
        return chargingStationRepository.findById(stationId)
                .orElseThrow(() -> new ResourceNotFoundException("Charging station not found with id: " + stationId));
    }

    private void validateConnectorBounds(Integer availableConnectors, Integer totalConnectors) {
        if (availableConnectors == null || totalConnectors == null) {
            throw new BadRequestException("Total and available connectors are required");
        }
        if (availableConnectors < 0 || availableConnectors > totalConnectors) {
            throw new BadRequestException(
                    "Available connectors must be between 0 and totalConnectors (" + totalConnectors + ")"
            );
        }
    }

    private void applyRequest(ChargingStation station, ChargingStationRequest request) {
        station.setName(request.getName().trim());
        station.setDescription(trimToNull(request.getDescription()));
        station.setAddress(request.getAddress().trim());
        station.setCity(request.getCity().trim());
        station.setState(request.getState().trim());
        station.setPincode(trimToNull(request.getPincode()));
        station.setLatitude(request.getLatitude());
        station.setLongitude(request.getLongitude());
        station.setOperatorName(trimToNull(request.getOperatorName()));
        station.setChargingPowerKw(request.getChargingPowerKw());
        station.setConnectorTypes(new LinkedHashSet<>(request.getConnectorTypes()));
        station.setTotalConnectors(request.getTotalConnectors());
        station.setAvailableConnectors(request.getAvailableConnectors());
        station.setPricePerKwh(request.getPricePerKwh());
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
