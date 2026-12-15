package com.ecoev;

import com.ecoev.entity.ChargingStation;
import com.ecoev.entity.Role;
import com.ecoev.entity.StationStatus;
import com.ecoev.entity.User;
import com.ecoev.repository.ChargingStationRepository;
import com.ecoev.repository.UserRepository;
import com.ecoev.repository.VehicleRepository;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ChargingStationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ChargingStationRepository chargingStationRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String userToken;
    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        chargingStationRepository.deleteAll();
        vehicleRepository.deleteAll();
        userRepository.deleteAll();

        userRepository.save(User.builder()
                .name("Regular User")
                .email("user@ecoev.com")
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

        userToken = loginAndGetToken("user@ecoev.com", "Password123!");
        adminToken = loginAndGetToken("admin@ecoev.com", "Password123!");
    }

    @Test
    void stationEndpointsShouldRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/stations"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(post("/api/admin/stations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminCanCreateStationAndRegularUserCannot() throws Exception {
        Map<String, Object> payload = buildStationPayload(
                "Eco EV Hub Sitabuldi",
                "Sitabuldi Main Road",
                "Nagpur",
                "Maharashtra",
                new BigDecimal("60.00"),
                List.of("CCS2", "TYPE_2"),
                4,
                3,
                new BigDecimal("18.50")
        );

        // Regular USER is forbidden from creating a station
        mockMvc.perform(post("/api/admin/stations")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // ADMIN can create a station
        mockMvc.perform(post("/api/admin/stations")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Eco EV Hub Sitabuldi"))
                .andExpect(jsonPath("$.city").value("Nagpur"))
                .andExpect(jsonPath("$.chargingPowerKw").value(60.0))
                .andExpect(jsonPath("$.totalConnectors").value(4))
                .andExpect(jsonPath("$.availableConnectors").value(3))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void authenticatedUserCanListSearchAndFilterOnlyActiveStations() throws Exception {
        long nagpurStationId = createStationAsAdmin(buildStationPayload(
                "Nagpur Fast Charge",
                "MIHAN Sector 2",
                "Nagpur",
                "Maharashtra",
                new BigDecimal("120.00"),
                List.of("CCS2", "CHADEMO"),
                6,
                5,
                new BigDecimal("20.00")
        ));

        createStationAsAdmin(buildStationPayload(
                "Pune City Charge",
                "FC Road",
                "Pune",
                "Maharashtra",
                new BigDecimal("22.00"),
                List.of("TYPE_2"),
                4,
                4,
                new BigDecimal("14.00")
        ));

        Map<String, Object> inactivePayload = buildStationPayload(
                "Nagpur Maintenance Hub",
                "Dharampeth",
                "Nagpur",
                "Maharashtra",
                new BigDecimal("50.00"),
                List.of("CCS2"),
                2,
                0,
                new BigDecimal("16.00")
        );
        inactivePayload.put("status", "INACTIVE");
        long inactiveId = createStationAsAdmin(inactivePayload);

        // Public listing only includes ACTIVE stations
        mockMvc.perform(get("/api/stations")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // Active station accessible by ID
        mockMvc.perform(get("/api/stations/" + nagpurStationId)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Nagpur Fast Charge"));

        // Inactive station is hidden from public getById
        mockMvc.perform(get("/api/stations/" + inactiveId)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        // Search by city returns only matching ACTIVE stations
        mockMvc.perform(get("/api/stations/search")
                        .param("city", "Nagpur")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(nagpurStationId));

        // Filter by connectorType returns only matching ACTIVE stations
        mockMvc.perform(get("/api/stations/filter")
                        .param("connectorType", "CCS2")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(nagpurStationId));

        mockMvc.perform(get("/api/stations/filter")
                        .param("connectorType", "TYPE_2")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].city").value("Pune"));
    }

    @Test
    void regularUserCannotUpdateChangeAvailabilityChangeStatusOrDeleteStations() throws Exception {
        Map<String, Object> payload = buildStationPayload(
                "Central EV Hub",
                "MG Road",
                "Nagpur",
                "Maharashtra",
                new BigDecimal("50.00"),
                List.of("CCS2"),
                4,
                4,
                new BigDecimal("17.00")
        );
        long stationId = createStationAsAdmin(payload);

        mockMvc.perform(get("/api/admin/stations")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/admin/stations/" + stationId)
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/admin/stations/" + stationId + "/availability")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("availableConnectors", 2))))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/admin/stations/" + stationId + "/status")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "INACTIVE"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/admin/stations/" + stationId)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanUpdateDetailsAvailabilityStatusAndDeactivateStation() throws Exception {
        long stationId = createStationAsAdmin(buildStationPayload(
                "Wardha Road Charger",
                "Wardha Road",
                "Nagpur",
                "Maharashtra",
                new BigDecimal("60.00"),
                List.of("CCS2"),
                5,
                5,
                new BigDecimal("19.00")
        ));

        Map<String, Object> updatePayload = buildStationPayload(
                "Wardha Road Supercharger",
                "Wardha Road Plot 12",
                "Nagpur",
                "Maharashtra",
                new BigDecimal("150.00"),
                List.of("CCS2", "TYPE_2"),
                6,
                4,
                new BigDecimal("21.50")
        );

        mockMvc.perform(put("/api/admin/stations/" + stationId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatePayload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Wardha Road Supercharger"))
                .andExpect(jsonPath("$.chargingPowerKw").value(150.0))
                .andExpect(jsonPath("$.totalConnectors").value(6));

        mockMvc.perform(patch("/api/admin/stations/" + stationId + "/availability")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("availableConnectors", 2))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableConnectors").value(2));

        mockMvc.perform(patch("/api/admin/stations/" + stationId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "UNDER_MAINTENANCE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNDER_MAINTENANCE"));

        // UNDER_MAINTENANCE station should not appear in public active listing
        mockMvc.perform(get("/api/stations")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // Soft-delete / deactivate
        mockMvc.perform(delete("/api/admin/stations/" + stationId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("success"));

        ChargingStation deactivated = chargingStationRepository.findById(stationId).orElseThrow();
        assertThat(deactivated.getStatus()).isEqualTo(StationStatus.INACTIVE);

        // Admin can still view deactivated stations
        mockMvc.perform(get("/api/admin/stations")
                        .param("status", "INACTIVE")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(stationId));
    }

    @Test
    void invalidConnectorTypesAndInvalidAvailabilityShouldBeRejected() throws Exception {
        // Invalid connector type in create body
        Map<String, Object> invalidConnectorPayload = buildStationPayload(
                "Bad Connector Station",
                "Main Street",
                "Nagpur",
                "Maharashtra",
                new BigDecimal("50.00"),
                List.of("SUPER_UNKNOWN_PLUG"),
                4,
                2,
                new BigDecimal("15.00")
        );

        mockMvc.perform(post("/api/admin/stations")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidConnectorPayload)))
                .andExpect(status().isBadRequest());

        // Invalid connectorType query parameter on filter endpoint
        mockMvc.perform(get("/api/stations/filter")
                        .param("connectorType", "INVALID_CONNECTOR")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Invalid availability (> totalConnectors) on create
        Map<String, Object> invalidAvailabilityPayload = buildStationPayload(
                "Invalid Availability Station",
                "Main Street",
                "Nagpur",
                "Maharashtra",
                new BigDecimal("50.00"),
                List.of("CCS2"),
                4,
                5,
                new BigDecimal("15.00")
        );

        mockMvc.perform(post("/api/admin/stations")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidAvailabilityPayload)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.availableConnectorsValid").exists());

        // Valid station created, then invalid availability updates rejected
        long stationId = createStationAsAdmin(buildStationPayload(
                "Valid Station",
                "Main Street",
                "Nagpur",
                "Maharashtra",
                new BigDecimal("50.00"),
                List.of("CCS2"),
                3,
                2,
                new BigDecimal("15.00")
        ));

        // Exceeds totalConnectors
        mockMvc.perform(patch("/api/admin/stations/" + stationId + "/availability")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("availableConnectors", 4))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Negative availability
        mockMvc.perform(patch("/api/admin/stations/" + stationId + "/availability")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("availableConnectors", -1))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.availableConnectors").exists());
    }

    private Map<String, Object> buildStationPayload(
            String name,
            String address,
            String city,
            String state,
            BigDecimal chargingPowerKw,
            List<String> connectorTypes,
            int totalConnectors,
            int availableConnectors,
            BigDecimal pricePerKwh) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("name", name);
        map.put("description", "EV charging station with amenities");
        map.put("address", address);
        map.put("city", city);
        map.put("state", state);
        map.put("pincode", "440001");
        map.put("latitude", new BigDecimal("21.145800"));
        map.put("longitude", new BigDecimal("79.088200"));
        map.put("operatorName", "EcoEV Grid");
        map.put("chargingPowerKw", chargingPowerKw);
        map.put("connectorTypes", connectorTypes);
        map.put("totalConnectors", totalConnectors);
        map.put("availableConnectors", availableConnectors);
        map.put("pricePerKwh", pricePerKwh);
        return map;
    }

    private long createStationAsAdmin(Map<String, Object> payload) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/admin/stations")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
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
