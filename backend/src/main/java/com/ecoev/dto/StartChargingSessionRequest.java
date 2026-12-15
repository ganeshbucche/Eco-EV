package com.ecoev.dto;

import com.ecoev.entity.ConnectorType;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request payload for starting a new EV charging session.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StartChargingSessionRequest {

    @NotNull(message = "Vehicle ID is required")
    private Long vehicleId;

    @NotNull(message = "Station ID is required")
    private Long stationId;

    @NotNull(message = "Connector type is required")
    private ConnectorType connectorType;
}
