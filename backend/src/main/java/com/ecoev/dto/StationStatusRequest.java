package com.ecoev.dto;

import com.ecoev.entity.StationStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request payload for updating the operational status of a charging station.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StationStatusRequest {

    @NotNull(message = "Station status is required")
    private StationStatus status;
}
