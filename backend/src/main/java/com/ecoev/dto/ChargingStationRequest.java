package com.ecoev.dto;

import com.ecoev.entity.ConnectorType;
import com.ecoev.entity.StationStatus;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Set;

/**
 * Request payload for creating or updating a charging station.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChargingStationRequest {

    @NotBlank(message = "Station name is required")
    @Size(max = 120, message = "Station name must not exceed 120 characters")
    private String name;

    @Size(max = 1000, message = "Description must not exceed 1000 characters")
    private String description;

    @NotBlank(message = "Address is required")
    @Size(max = 255, message = "Address must not exceed 255 characters")
    private String address;

    @NotBlank(message = "City is required")
    @Size(max = 100, message = "City must not exceed 100 characters")
    private String city;

    @NotBlank(message = "State is required")
    @Size(max = 100, message = "State must not exceed 100 characters")
    private String state;

    @Size(max = 20, message = "Pincode must not exceed 20 characters")
    private String pincode;

    @DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
    @DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90")
    @Digits(integer = 3, fraction = 6, message = "Latitude must have at most 3 integer digits and 6 decimal places")
    private BigDecimal latitude;

    @DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
    @DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180")
    @Digits(integer = 3, fraction = 6, message = "Longitude must have at most 3 integer digits and 6 decimal places")
    private BigDecimal longitude;

    @Size(max = 120, message = "Operator name must not exceed 120 characters")
    private String operatorName;

    @NotNull(message = "Charging power is required")
    @DecimalMin(value = "0.1", message = "Charging power must be greater than 0")
    @Digits(integer = 5, fraction = 2, message = "Charging power must have at most 5 integer digits and 2 decimal places")
    private BigDecimal chargingPowerKw;

    @NotEmpty(message = "At least one connector type is required")
    private Set<ConnectorType> connectorTypes;

    @NotNull(message = "Total connectors is required")
    @Min(value = 1, message = "Total connectors must be at least 1")
    private Integer totalConnectors;

    @NotNull(message = "Available connectors is required")
    @Min(value = 0, message = "Available connectors cannot be negative")
    private Integer availableConnectors;

    @DecimalMin(value = "0.0", message = "Price per kWh cannot be negative")
    @Digits(integer = 5, fraction = 2, message = "Price per kWh must have at most 5 integer digits and 2 decimal places")
    private BigDecimal pricePerKwh;

    private StationStatus status;

    @AssertTrue(message = "Available connectors cannot exceed total connectors")
    public boolean isAvailableConnectorsValid() {
        if (totalConnectors == null || availableConnectors == null) {
            return true;
        }
        return availableConnectors <= totalConnectors;
    }
}
