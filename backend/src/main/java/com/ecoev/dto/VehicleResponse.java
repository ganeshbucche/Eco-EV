package com.ecoev.dto;

import com.ecoev.entity.ConnectorType;
import com.ecoev.entity.Vehicle;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Safe vehicle representation returned by vehicle endpoints.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VehicleResponse {

    private Long id;
    private Long userId;
    private String make;
    private String model;
    private String registrationNumber;
    private Integer year;
    private BigDecimal batteryCapacityKwh;
    private ConnectorType connectorType;
    private Boolean isDefault;
    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static VehicleResponse fromEntity(Vehicle vehicle) {
        return VehicleResponse.builder()
                .id(vehicle.getId())
                .userId(vehicle.getUser().getId())
                .make(vehicle.getMake())
                .model(vehicle.getModel())
                .registrationNumber(vehicle.getRegistrationNumber())
                .year(vehicle.getYear())
                .batteryCapacityKwh(vehicle.getBatteryCapacityKwh())
                .connectorType(vehicle.getConnectorType())
                .isDefault(vehicle.getIsDefault())
                .active(vehicle.getActive())
                .createdAt(vehicle.getCreatedAt())
                .updatedAt(vehicle.getUpdatedAt())
                .build();
    }
}
