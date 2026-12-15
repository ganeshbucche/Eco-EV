package com.ecoev.dto;

import com.ecoev.entity.ConnectorType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Request payload for creating or updating an EV vehicle.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VehicleRequest {

    @NotBlank(message = "Make is required")
    @Size(max = 80, message = "Make must not exceed 80 characters")
    private String make;

    @NotBlank(message = "Model is required")
    @Size(max = 80, message = "Model must not exceed 80 characters")
    private String model;

    @NotBlank(message = "Registration number is required")
    @Size(max = 30, message = "Registration number must not exceed 30 characters")
    private String registrationNumber;

    @ValidVehicleYear
    private Integer year;

    @NotNull(message = "Battery capacity is required")
    @DecimalMin(value = "0.1", message = "Battery capacity must be greater than 0")
    @Digits(integer = 4, fraction = 2, message = "Battery capacity must have at most 4 integer digits and 2 decimal places")
    private BigDecimal batteryCapacityKwh;

    @NotNull(message = "Connector type is required")
    private ConnectorType connectorType;

    private Boolean isDefault;
}
