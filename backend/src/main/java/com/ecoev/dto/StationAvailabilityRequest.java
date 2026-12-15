package com.ecoev.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request payload for updating connector availability at a charging station.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StationAvailabilityRequest {

    @NotNull(message = "Available connectors is required")
    @Min(value = 0, message = "Available connectors cannot be negative")
    private Integer availableConnectors;
}
