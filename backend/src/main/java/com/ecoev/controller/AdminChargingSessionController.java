package com.ecoev.controller;

import com.ecoev.dto.ChargingSessionResponse;
import com.ecoev.service.ChargingSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Explicitly authorized ADMIN-only endpoints for viewing platform-wide charging sessions.
 */
@RestController
@RequestMapping("/api/admin/sessions")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminChargingSessionController {

    private final ChargingSessionService chargingSessionService;

    @GetMapping
    public ResponseEntity<List<ChargingSessionResponse>> getAllSessions() {
        return ResponseEntity.ok(chargingSessionService.getAllSessionsForAdmin());
    }
}
