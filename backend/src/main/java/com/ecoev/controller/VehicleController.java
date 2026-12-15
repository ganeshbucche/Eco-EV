package com.ecoev.controller;

import com.ecoev.dto.VehicleRequest;
import com.ecoev.dto.VehicleResponse;
import com.ecoev.security.UserPrincipal;
import com.ecoev.service.VehicleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * REST endpoints for managing the authenticated user's electric vehicles.
 */
@RestController
@RequestMapping("/api/vehicles")
@RequiredArgsConstructor
public class VehicleController {

    private final VehicleService vehicleService;

    @PostMapping
    public ResponseEntity<VehicleResponse> createVehicle(
            Authentication authentication,
            @Valid @RequestBody VehicleRequest request) {
        VehicleResponse created = vehicleService.createVehicle(getAuthenticatedUserId(authentication), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<List<VehicleResponse>> getMyVehicles(Authentication authentication) {
        return ResponseEntity.ok(vehicleService.getMyVehicles(getAuthenticatedUserId(authentication)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<VehicleResponse> getVehicleById(
            Authentication authentication,
            @PathVariable Long id) {
        return ResponseEntity.ok(vehicleService.getVehicleById(getAuthenticatedUserId(authentication), id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<VehicleResponse> updateVehicle(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody VehicleRequest request) {
        return ResponseEntity.ok(vehicleService.updateVehicle(getAuthenticatedUserId(authentication), id, request));
    }

    @PatchMapping("/{id}/default")
    public ResponseEntity<VehicleResponse> setDefaultVehicle(
            Authentication authentication,
            @PathVariable Long id) {
        return ResponseEntity.ok(vehicleService.setDefaultVehicle(getAuthenticatedUserId(authentication), id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteVehicle(
            Authentication authentication,
            @PathVariable Long id) {
        vehicleService.deleteVehicle(getAuthenticatedUserId(authentication), id);
        return ResponseEntity.ok(Map.of(
                "status", "success",
                "message", "Vehicle deleted successfully"
        ));
    }

    private Long getAuthenticatedUserId(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal) {
            return principal.getId();
        }
        throw new AccessDeniedException("Authenticated user principal is required");
    }
}
