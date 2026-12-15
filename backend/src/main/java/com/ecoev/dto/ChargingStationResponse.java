package com.ecoev.dto;

import com.ecoev.entity.ChargingStation;
import com.ecoev.entity.ConnectorType;
import com.ecoev.entity.StationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Safe response representation of a charging station.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChargingStationResponse {

    private Long id;
    private String name;
    private String description;
    private String address;
    private String city;
    private String state;
    private String pincode;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private String operatorName;
    private BigDecimal chargingPowerKw;
    private Set<ConnectorType> connectorTypes;
    private Integer totalConnectors;
    private Integer availableConnectors;
    private BigDecimal pricePerKwh;
    private StationStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ChargingStationResponse fromEntity(ChargingStation station) {
        return ChargingStationResponse.builder()
                .id(station.getId())
                .name(station.getName())
                .description(station.getDescription())
                .address(station.getAddress())
                .city(station.getCity())
                .state(station.getState())
                .pincode(station.getPincode())
                .latitude(station.getLatitude())
                .longitude(station.getLongitude())
                .operatorName(station.getOperatorName())
                .chargingPowerKw(station.getChargingPowerKw())
                .connectorTypes(new LinkedHashSet<>(station.getConnectorTypes()))
                .totalConnectors(station.getTotalConnectors())
                .availableConnectors(station.getAvailableConnectors())
                .pricePerKwh(station.getPricePerKwh())
                .status(station.getStatus())
                .createdAt(station.getCreatedAt())
                .updatedAt(station.getUpdatedAt())
                .build();
    }
}
