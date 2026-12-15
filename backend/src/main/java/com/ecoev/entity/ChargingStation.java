package com.ecoev.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * JPA entity representing an EV charging station.
 */
@Entity
@Table(name = "charging_stations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChargingStation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Station name is required")
    @Size(max = 120, message = "Station name must not exceed 120 characters")
    @Column(nullable = false, length = 120)
    private String name;

    @Size(max = 1000, message = "Description must not exceed 1000 characters")
    @Column(length = 1000)
    private String description;

    @NotBlank(message = "Address is required")
    @Size(max = 255, message = "Address must not exceed 255 characters")
    @Column(nullable = false, length = 255)
    private String address;

    @NotBlank(message = "City is required")
    @Size(max = 100, message = "City must not exceed 100 characters")
    @Column(nullable = false, length = 100)
    private String city;

    @NotBlank(message = "State is required")
    @Size(max = 100, message = "State must not exceed 100 characters")
    @Column(nullable = false, length = 100)
    private String state;

    @Size(max = 20, message = "Pincode must not exceed 20 characters")
    @Column(length = 20)
    private String pincode;

    @DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
    @DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90")
    @Digits(integer = 3, fraction = 6, message = "Latitude must have at most 3 integer digits and 6 decimal places")
    @Column(precision = 9, scale = 6)
    private BigDecimal latitude;

    @DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
    @DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180")
    @Digits(integer = 3, fraction = 6, message = "Longitude must have at most 3 integer digits and 6 decimal places")
    @Column(precision = 9, scale = 6)
    private BigDecimal longitude;

    @Size(max = 120, message = "Operator name must not exceed 120 characters")
    @Column(name = "operator_name", length = 120)
    private String operatorName;

    @NotNull(message = "Charging power is required")
    @DecimalMin(value = "0.1", message = "Charging power must be greater than 0")
    @Digits(integer = 5, fraction = 2, message = "Charging power must have at most 5 integer digits and 2 decimal places")
    @Column(name = "charging_power_kw", nullable = false, precision = 7, scale = 2)
    private BigDecimal chargingPowerKw;

    @NotEmpty(message = "At least one connector type is required")
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
        name = "charging_station_connectors",
        joinColumns = @JoinColumn(name = "station_id")
    )
    @Enumerated(EnumType.STRING)
    @Column(name = "connector_type", nullable = false, length = 20)
    @Builder.Default
    private Set<ConnectorType> connectorTypes = new LinkedHashSet<>();

    @NotNull(message = "Total connectors is required")
    @Min(value = 1, message = "Total connectors must be at least 1")
    @Column(name = "total_connectors", nullable = false)
    private Integer totalConnectors;

    @NotNull(message = "Available connectors is required")
    @Min(value = 0, message = "Available connectors cannot be negative")
    @Column(name = "available_connectors", nullable = false)
    private Integer availableConnectors;

    @DecimalMin(value = "0.0", message = "Price per kWh cannot be negative")
    @Digits(integer = 5, fraction = 2, message = "Price per kWh must have at most 5 integer digits and 2 decimal places")
    @Column(name = "price_per_kwh", precision = 7, scale = 2)
    private BigDecimal pricePerKwh;

    @NotNull(message = "Station status is required")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private StationStatus status = StationStatus.ACTIVE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @AssertTrue(message = "Available connectors cannot exceed total connectors")
    public boolean isAvailableConnectorsValid() {
        if (totalConnectors == null || availableConnectors == null) {
            return true;
        }
        return availableConnectors <= totalConnectors;
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.status == null) {
            this.status = StationStatus.ACTIVE;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
