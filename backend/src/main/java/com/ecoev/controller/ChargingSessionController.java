package com.ecoev.controller;

import com.ecoev.dto.ChargingSessionResponse;
import com.ecoev.dto.EndChargingSessionRequest;
import com.ecoev.dto.StartChargingSessionRequest;
import com.ecoev.security.UserPrincipal;
import com.ecoev.service.ChargingSessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Authenticated user REST endpoints for EV charging session lifecycle management.
 */
@RestController
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
public class ChargingSessionController {

    private final ChargingSessionService chargingSessionService;

    @PostMapping("/start")
    public ResponseEntity<ChargingSessionResponse> startSession(
            Authentication authentication,
            @Valid @RequestBody StartChargingSessionRequest request) {
        ChargingSessionResponse created = chargingSessionService.startSession(
                getAuthenticatedUserId(authentication),
                request
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PatchMapping("/{id}/end")
    public ResponseEntity<ChargingSessionResponse> endSession(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody EndChargingSessionRequest request) {
        return ResponseEntity.ok(
                chargingSessionService.endSession(getAuthenticatedUserId(authentication), id, request)
        );
    }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<ChargingSessionResponse> cancelSession(
            Authentication authentication,
            @PathVariable Long id) {
        return ResponseEntity.ok(
                chargingSessionService.cancelSession(getAuthenticatedUserId(authentication), id)
        );
    }

    @GetMapping
    public ResponseEntity<List<ChargingSessionResponse>> getMySessions(Authentication authentication) {
        return ResponseEntity.ok(
                chargingSessionService.getMySessions(getAuthenticatedUserId(authentication))
        );
    }

    @GetMapping("/active")
    public ResponseEntity<List<ChargingSessionResponse>> getActiveSessions(Authentication authentication) {
        return ResponseEntity.ok(
                chargingSessionService.getActiveSessions(getAuthenticatedUserId(authentication))
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<ChargingSessionResponse> getSessionById(
            Authentication authentication,
            @PathVariable Long id) {
        return ResponseEntity.ok(
                chargingSessionService.getSessionById(getAuthenticatedUserId(authentication), id)
        );
    }

    private Long getAuthenticatedUserId(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal) {
            return principal.getId();
        }
        throw new AccessDeniedException("Authenticated user principal is required");
    }
}
