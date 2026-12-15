package com.ecoev.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Request payload for completing an active charging session.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EndChargingSessionRequest {

    @NotNull(message = "Energy consumed is required")
    @DecimalMin(value = "0.001", message = "Energy consumed must be greater than 0")
    @Digits(integer = 6, fraction = 3, message = "Energy consumed must have at most 6 integer digits and 3 decimal places")
    private BigDecimal energyConsumedKwh;
}
