package com.ecoev.controller;

import com.ecoev.dto.ChargingStationRequest;
import com.ecoev.dto.ChargingStationResponse;
import com.ecoev.dto.StationAvailabilityRequest;
import com.ecoev.dto.StationStatusRequest;
import com.ecoev.entity.StationStatus;
import com.ecoev.service.ChargingStationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * ADMIN-only REST endpoints for creating, updating, and managing charging stations.
 */
@RestController
@RequestMapping("/api/admin/stations")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminChargingStationController {

    private final ChargingStationService chargingStationService;

    @PostMapping
    public ResponseEntity<ChargingStationResponse> createStation(
            @Valid @RequestBody ChargingStationRequest request) {
        ChargingStationResponse created = chargingStationService.createStation(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<List<ChargingStationResponse>> getAllStations(
            @RequestParam(required = false) StationStatus status) {
        return ResponseEntity.ok(chargingStationService.getAllStationsForAdmin(status));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ChargingStationResponse> updateStation(
            @PathVariable Long id,
            @Valid @RequestBody ChargingStationRequest request) {
        return ResponseEntity.ok(chargingStationService.updateStation(id, request));
    }

    @PatchMapping("/{id}/availability")
    public ResponseEntity<ChargingStationResponse> updateAvailability(
            @PathVariable Long id,
            @Valid @RequestBody StationAvailabilityRequest request) {
        return ResponseEntity.ok(
                chargingStationService.updateAvailability(id, request.getAvailableConnectors())
        );
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ChargingStationResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody StationStatusRequest request) {
        return ResponseEntity.ok(chargingStationService.updateStatus(id, request.getStatus()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deactivateStation(@PathVariable Long id) {
        chargingStationService.deactivateStation(id);
        return ResponseEntity.ok(Map.of(
                "status", "success",
                "message", "Charging station deactivated successfully"
        ));
    }
}
