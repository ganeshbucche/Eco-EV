package com.ecoev.controller;

import com.ecoev.dto.ChargingStationResponse;
import com.ecoev.entity.ConnectorType;
import com.ecoev.service.ChargingStationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Authenticated user REST endpoints for discovering and filtering active charging stations.
 */
@RestController
@RequestMapping("/api/stations")
@RequiredArgsConstructor
public class ChargingStationController {

    private final ChargingStationService chargingStationService;

    @GetMapping
    public ResponseEntity<List<ChargingStationResponse>> getAllActiveStations() {
        return ResponseEntity.ok(chargingStationService.getAllActiveStations());
    }

    @GetMapping("/search")
    public ResponseEntity<List<ChargingStationResponse>> searchStationsByCity(
            @RequestParam String city,
            @RequestParam(required = false) ConnectorType connectorType) {
        return ResponseEntity.ok(chargingStationService.searchActiveStationsByCity(city, connectorType));
    }

    @GetMapping("/filter")
    public ResponseEntity<List<ChargingStationResponse>> filterStationsByConnectorType(
            @RequestParam ConnectorType connectorType,
            @RequestParam(required = false) String city) {
        return ResponseEntity.ok(chargingStationService.filterActiveStationsByConnectorType(connectorType, city));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ChargingStationResponse> getActiveStationById(@PathVariable Long id) {
        return ResponseEntity.ok(chargingStationService.getActiveStationById(id));
    }
}
