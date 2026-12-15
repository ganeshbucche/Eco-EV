package com.ecoev;

import com.ecoev.entity.ChargingStation;
import com.ecoev.entity.ConnectorType;
import com.ecoev.entity.Role;
import com.ecoev.entity.SessionStatus;
import com.ecoev.entity.StationStatus;
import com.ecoev.entity.User;
import com.ecoev.entity.Vehicle;
import com.ecoev.repository.ChargingSessionRepository;
import com.ecoev.repository.ChargingStationRepository;
import com.ecoev.repository.UserRepository;
import com.ecoev.repository.VehicleRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ChargingSessionIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ChargingSessionRepository chargingSessionRepository;

    @Autowired
    private ChargingStationRepository chargingStationRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User userA;
    private User userB;
    private Vehicle vehicleA;
    private Vehicle vehicleB;
    private ChargingStation activeStation;
    private ChargingStation inactiveStation;
    private ChargingStation fullStation;

    private String userAToken;
    private String userBToken;
    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        chargingSessionRepository.deleteAll();
        chargingStationRepository.deleteAll();
        vehicleRepository.deleteAll();
        userRepository.deleteAll();

        userA = userRepository.save(User.builder()
                .name("User A")
                .email("usera@ecoev.com")
                .password(passwordEncoder.encode("Password123!"))
                .role(Role.USER)
                .active(true)
                .build());

        userB = userRepository.save(User.builder()
                .name("User B")
                .email("userb@ecoev.com")
                .password(passwordEncoder.encode("Password123!"))
                .role(Role.USER)
                .active(true)
                .build());

        userRepository.save(User.builder()
                .name("Admin User")
                .email("admin@ecoev.com")
                .password(passwordEncoder.encode("Password123!"))
                .role(Role.ADMIN)
                .active(true)
                .build());

        vehicleA = vehicleRepository.save(Vehicle.builder()
                .user(userA)
                .make("Tata")
                .model("Nexon EV")
                .registrationNumber("MH12EV1111")
                .year(2024)
                .batteryCapacityKwh(new BigDecimal("40.50"))
                .connectorType(ConnectorType.CCS2)
                .isDefault(true)
                .active(true)
                .build());

        vehicleB = vehicleRepository.save(Vehicle.builder()
                .user(userB)
                .make("MG")
                .model("ZS EV")
                .registrationNumber("MH12EV2222")
                .year(2024)
                .batteryCapacityKwh(new BigDecimal("50.30"))
                .connectorType(ConnectorType.CCS2)
                .isDefault(true)
                .active(true)
                .build());

        activeStation = chargingStationRepository.save(ChargingStation.builder()
                .name("Nagpur EV Hub")
                .address("Sitabuldi")
                .city("Nagpur")
                .state("Maharashtra")
                .chargingPowerKw(new BigDecimal("60.00"))
                .connectorTypes(new LinkedHashSet<>(List.of(ConnectorType.CCS2, ConnectorType.TYPE_2)))
                .totalConnectors(3)
                .availableConnectors(2)
                .pricePerKwh(new BigDecimal("18.50"))
                .status(StationStatus.ACTIVE)
                .build());

        inactiveStation = chargingStationRepository.save(ChargingStation.builder()
                .name("Inactive Hub")
                .address("Dharampeth")
                .city("Nagpur")
                .state("Maharashtra")
                .chargingPowerKw(new BigDecimal("50.00"))
                .connectorTypes(new LinkedHashSet<>(List.of(ConnectorType.CCS2)))
                .totalConnectors(2)
                .availableConnectors(2)
                .pricePerKwh(new BigDecimal("15.00"))
                .status(StationStatus.INACTIVE)
                .build());

        fullStation = chargingStationRepository.save(ChargingStation.builder()
                .name("Full Hub")
                .address("MIHAN")
                .city("Nagpur")
                .state("Maharashtra")
                .chargingPowerKw(new BigDecimal("120.00"))
                .connectorTypes(new LinkedHashSet<>(List.of(ConnectorType.CCS2)))
                .totalConnectors(2)
                .availableConnectors(0)
                .pricePerKwh(new BigDecimal("20.00"))
                .status(StationStatus.ACTIVE)
                .build());

        userAToken = loginAndGetToken("usera@ecoev.com", "Password123!");
        userBToken = loginAndGetToken("userb@ecoev.com", "Password123!");
        adminToken = loginAndGetToken("admin@ecoev.com", "Password123!");
    }

    @AfterEach
    void tearDown() {
        chargingSessionRepository.deleteAll();
    }

    @Test
    void startSessionDecreasesAvailabilityAndSnapshotsPrice() throws Exception {
        Map<String, Object> request = Map.of(
                "userId", userB.getId(), // Ignored by backend
                "pricePerKwh", new BigDecimal("0.01"), // Ignored by backend
                "vehicleId", vehicleA.getId(),
                "stationId", activeStation.getId(),
                "connectorType", "CCS2"
        );

        mockMvc.perform(post("/api/sessions/start")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.userId").value(userA.getId()))
                .andExpect(jsonPath("$.vehicleId").value(vehicleA.getId()))
                .andExpect(jsonPath("$.stationId").value(activeStation.getId()))
                .andExpect(jsonPath("$.connectorType").value("CCS2"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.pricePerKwh").value(18.5))
                .andExpect(jsonPath("$.startedAt").isNotEmpty())
                .andExpect(jsonPath("$.endedAt").isEmpty());

        ChargingStation updatedStation = chargingStationRepository.findById(activeStation.getId()).orElseThrow();
        assertThat(updatedStation.getAvailableConnectors()).isEqualTo(1);
    }

    @Test
    void startSessionValidatesVehicleOwnershipStationStatusAvailabilityConnectorAndConcurrency() throws Exception {
        // User A cannot use User B's vehicle
        mockMvc.perform(post("/api/sessions/start")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "vehicleId", vehicleB.getId(),
                                "stationId", activeStation.getId(),
                                "connectorType", "CCS2"
                        ))))
                .andExpect(status().isNotFound());

        // Cannot start at inactive station
        mockMvc.perform(post("/api/sessions/start")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "vehicleId", vehicleA.getId(),
                                "stationId", inactiveStation.getId(),
                                "connectorType", "CCS2"
                        ))))
                .andExpect(status().isConflict());

        // Cannot start when no connectors are available
        mockMvc.perform(post("/api/sessions/start")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "vehicleId", vehicleA.getId(),
                                "stationId", fullStation.getId(),
                                "connectorType", "CCS2"
                        ))))
                .andExpect(status().isConflict());

        // Unsupported connector type for vehicle/station rejected with 400
        mockMvc.perform(post("/api/sessions/start")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "vehicleId", vehicleA.getId(),
                                "stationId", activeStation.getId(),
                                "connectorType", "TYPE_2"
                        ))))
                .andExpect(status().isBadRequest());

        // Start valid session for vehicleA
        startSessionViaApi(userAToken, vehicleA.getId(), activeStation.getId(), ConnectorType.CCS2);

        // Cannot start second simultaneous session with the same vehicle
        mockMvc.perform(post("/api/sessions/start")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "vehicleId", vehicleA.getId(),
                                "stationId", activeStation.getId(),
                                "connectorType", "CCS2"
                        ))))
                .andExpect(status().isConflict());
    }

    @Test
    void endSessionCalculatesTotalCostRestoresAvailabilityAndBlocksRepeatedEndOrCancel() throws Exception {
        long sessionId = startSessionViaApi(userAToken, vehicleA.getId(), activeStation.getId(), ConnectorType.CCS2);

        assertThat(chargingStationRepository.findById(activeStation.getId()).orElseThrow().getAvailableConnectors())
                .isEqualTo(1);

        // Invalid energy consumption rejected
        mockMvc.perform(patch("/api/sessions/" + sessionId + "/end")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("energyConsumedKwh", BigDecimal.ZERO))))
                .andExpect(status().isBadRequest());

        // Reload station before updating price so we don't overwrite decremented availableConnectors
        ChargingStation reloadedStation = chargingStationRepository.findById(activeStation.getId()).orElseThrow();
        reloadedStation.setPricePerKwh(new BigDecimal("99.00"));
        chargingStationRepository.save(reloadedStation);

        // End session with 12.500 kWh * 18.50 = 231.25
        mockMvc.perform(patch("/api/sessions/" + sessionId + "/end")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "energyConsumedKwh", new BigDecimal("12.500")
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.energyConsumedKwh").value(12.5))
                .andExpect(jsonPath("$.pricePerKwh").value(18.5))
                .andExpect(jsonPath("$.totalCost").value(231.25))
                .andExpect(jsonPath("$.endedAt").isNotEmpty());

        assertThat(chargingStationRepository.findById(activeStation.getId()).orElseThrow().getAvailableConnectors())
                .isEqualTo(2);

        // Repeated end and cancel do not succeed and do not release connectors twice
        mockMvc.perform(patch("/api/sessions/" + sessionId + "/end")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "energyConsumedKwh", new BigDecimal("5.000")
                        ))))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/api/sessions/" + sessionId + "/cancel")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isConflict());

        assertThat(chargingStationRepository.findById(activeStation.getId()).orElseThrow().getAvailableConnectors())
                .isEqualTo(2);
    }

    @Test
    void cancelSessionReleasesConnectorOnceAndRejectsRepeatedCancelOrEnd() throws Exception {
        long sessionId = startSessionViaApi(userAToken, vehicleA.getId(), activeStation.getId(), ConnectorType.CCS2);

        assertThat(chargingStationRepository.findById(activeStation.getId()).orElseThrow().getAvailableConnectors())
                .isEqualTo(1);

        mockMvc.perform(patch("/api/sessions/" + sessionId + "/cancel")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.endedAt").isNotEmpty());

        assertThat(chargingStationRepository.findById(activeStation.getId()).orElseThrow().getAvailableConnectors())
                .isEqualTo(2);

        mockMvc.perform(patch("/api/sessions/" + sessionId + "/cancel")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/api/sessions/" + sessionId + "/end")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "energyConsumedKwh", new BigDecimal("10.000")
                        ))))
                .andExpect(status().isConflict());

        assertThat(chargingStationRepository.findById(activeStation.getId()).orElseThrow().getAvailableConnectors())
                .isEqualTo(2);
    }

    @Test
    void crossUserSessionAccessEndCancelAndAdminHistoryAreEnforced() throws Exception {
        long sessionAId = startSessionViaApi(userAToken, vehicleA.getId(), activeStation.getId(), ConnectorType.CCS2);
        long sessionBId = startSessionViaApi(userBToken, vehicleB.getId(), activeStation.getId(), ConnectorType.CCS2);

        // User B cannot view, end, or cancel User A's session (404 Not Found)
        mockMvc.perform(get("/api/sessions/" + sessionAId)
                        .header("Authorization", "Bearer " + userBToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/sessions/" + sessionAId + "/end")
                        .header("Authorization", "Bearer " + userBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "energyConsumedKwh", new BigDecimal("10.000")
                        ))))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/sessions/" + sessionAId + "/cancel")
                        .header("Authorization", "Bearer " + userBToken))
                .andExpect(status().isNotFound());

        assertThat(chargingSessionRepository.findById(sessionAId).orElseThrow().getStatus())
                .isEqualTo(SessionStatus.IN_PROGRESS);

        // User A lists only their own sessions and active sessions
        mockMvc.perform(get("/api/sessions")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(sessionAId));

        mockMvc.perform(get("/api/sessions/active")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(sessionAId));

        // Unauthenticated session access rejected
        mockMvc.perform(get("/api/sessions"))
                .andExpect(status().isUnauthorized());

        // USER cannot access ADMIN session history; ADMIN sees all sessions
        mockMvc.perform(get("/api/admin/sessions")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/sessions")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // Verify sessionB is also accessible by User B
        mockMvc.perform(get("/api/sessions/" + sessionBId)
                        .header("Authorization", "Bearer " + userBToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(userB.getId()));
    }

    private long startSessionViaApi(
            String token,
            Long vehicleId,
            Long stationId,
            ConnectorType connectorType) throws Exception {

        MvcResult result = mockMvc.perform(post("/api/sessions/start")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "vehicleId", vehicleId,
                                "stationId", stationId,
                                "connectorType", connectorType.name()
                        ))))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("id").asLong();
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", password
                        ))))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asString();
    }
}
