package com.ecoev.dto;

import com.ecoev.entity.ChargingSession;
import com.ecoev.entity.ConnectorType;
import com.ecoev.entity.SessionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Safe response representation of a charging session.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChargingSessionResponse {

    private Long id;
    private Long userId;
    private Long vehicleId;
    private String vehicleRegistrationNumber;
    private Long stationId;
    private String stationName;
    private ConnectorType connectorType;
    private SessionStatus status;
    private LocalDateTime startedAt;
    private LocalDateTime endedAt;
    private BigDecimal energyConsumedKwh;
    private BigDecimal pricePerKwh;
    private BigDecimal totalCost;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ChargingSessionResponse fromEntity(ChargingSession session) {
        return ChargingSessionResponse.builder()
                .id(session.getId())
                .userId(session.getUser().getId())
                .vehicleId(session.getVehicle().getId())
                .vehicleRegistrationNumber(session.getVehicle().getRegistrationNumber())
                .stationId(session.getChargingStation().getId())
                .stationName(session.getChargingStation().getName())
                .connectorType(session.getConnectorType())
                .status(session.getStatus())
                .startedAt(session.getStartedAt())
                .endedAt(session.getEndedAt())
                .energyConsumedKwh(session.getEnergyConsumedKwh())
                .pricePerKwh(session.getPricePerKwh())
                .totalCost(session.getTotalCost())
                .createdAt(session.getCreatedAt())
                .updatedAt(session.getUpdatedAt())
                .build();
    }
}
