package com.ecoev;

import com.ecoev.entity.ConnectorType;
import com.ecoev.entity.Role;
import com.ecoev.entity.User;
import com.ecoev.entity.Vehicle;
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
import java.time.Year;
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
class VehicleIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Long userAId;
    private Long userBId;
    private String userAToken;
    private String userBToken;
    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        vehicleRepository.deleteAll();
        userRepository.deleteAll();

        User userA = userRepository.save(User.builder()
                .name("Ganesh Bucche")
                .email("ganesh@ecoev.com")
                .password(passwordEncoder.encode("Password123!"))
                .role(Role.USER)
                .active(true)
                .build());

        User userB = userRepository.save(User.builder()
                .name("Test User")
                .email("testuser@ecoev.com")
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

        userAId = userA.getId();
        userBId = userB.getId();

        userAToken = loginAndGetToken("ganesh@ecoev.com", "Password123!");
        userBToken = loginAndGetToken("testuser@ecoev.com", "Password123!");
        adminToken = loginAndGetToken("admin@ecoev.com", "Password123!");
    }

    @Test
    void vehicleEndpointsShouldRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/vehicles"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(post("/api/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createFirstVehicleShouldAutoAssignDefaultAndUseAuthenticatedUserId() throws Exception {
        Map<String, Object> request = Map.of(
                "userId", userBId, // Should be ignored; owner must come from JWT principal
                "make", "Tata",
                "model", "Nexon EV",
                "registrationNumber", "mh12ev1001",
                "year", Year.now().getValue(),
                "batteryCapacityKwh", new BigDecimal("40.50"),
                "connectorType", "CCS2",
                "isDefault", false
        );

        mockMvc.perform(post("/api/vehicles")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.userId").value(userAId))
                .andExpect(jsonPath("$.make").value("Tata"))
                .andExpect(jsonPath("$.model").value("Nexon EV"))
                .andExpect(jsonPath("$.registrationNumber").value("MH12EV1001"))
                .andExpect(jsonPath("$.batteryCapacityKwh").value(40.5))
                .andExpect(jsonPath("$.connectorType").value("CCS2"))
                .andExpect(jsonPath("$.isDefault").value(true))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void createVehicleShouldValidateYearAndBatteryCapacity() throws Exception {
        int tooOldYear = 1989;
        int tooFutureYear = Year.now().getValue() + 2;

        Map<String, Object> oldVehicle = Map.of(
                "make", "Tesla",
                "model", "Roadster",
                "registrationNumber", "KA01EV0001",
                "year", tooOldYear,
                "batteryCapacityKwh", new BigDecimal("53.00"),
                "connectorType", "TYPE_2"
        );

        mockMvc.perform(post("/api/vehicles")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(oldVehicle)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.year").exists());

        Map<String, Object> futureVehicle = Map.of(
                "make", "Tesla",
                "model", "Model 3",
                "registrationNumber", "KA01EV0002",
                "year", tooFutureYear,
                "batteryCapacityKwh", new BigDecimal("0.00"),
                "connectorType", "CCS2"
        );

        mockMvc.perform(post("/api/vehicles")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(futureVehicle)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.year").exists())
                .andExpect(jsonPath("$.validationErrors.batteryCapacityKwh").exists());
    }

    @Test
    void createVehicleShouldRejectDuplicateRegistrationNumber() throws Exception {
        createVehicleViaApi(userAToken, "MG", "ZS EV", "DL01EV1234", 2024, "50.30", ConnectorType.CCS2, true);

        Map<String, Object> duplicate = Map.of(
                "make", "BYD",
                "model", "Atto 3",
                "registrationNumber", "dl01ev1234",
                "year", 2025,
                "batteryCapacityKwh", new BigDecimal("60.48"),
                "connectorType", "CCS2"
        );

        mockMvc.perform(post("/api/vehicles")
                        .header("Authorization", "Bearer " + userBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicate)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void defaultSwitchingAndSoftDeleteShouldMaintainSingleDefault() throws Exception {
        long firstId = createVehicleViaApi(
                userAToken, "Tata", "Tiago EV", "MH14EV1111", 2023, "24.00", ConnectorType.CCS2, false);
        long secondId = createVehicleViaApi(
                userAToken, "Hyundai", "Ioniq 5", "MH14EV2222", 2024, "72.60", ConnectorType.CCS2, false);

        mockMvc.perform(get("/api/vehicles/" + firstId)
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isDefault").value(true));

        mockMvc.perform(get("/api/vehicles/" + secondId)
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isDefault").value(false));

        // Switch default to second vehicle and verify previous default is cleared
        mockMvc.perform(patch("/api/vehicles/" + secondId + "/default")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isDefault").value(true));

        mockMvc.perform(get("/api/vehicles/" + firstId)
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isDefault").value(false));

        // Soft-delete the current default vehicle (secondId) and verify firstId becomes default
        mockMvc.perform(delete("/api/vehicles/" + secondId)
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("success"));

        Vehicle deleted = vehicleRepository.findById(secondId).orElseThrow();
        assertThat(deleted.getActive()).isFalse();
        assertThat(deleted.getIsDefault()).isFalse();

        mockMvc.perform(get("/api/vehicles")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(firstId))
                .andExpect(jsonPath("$[0].isDefault").value(true));

        // Deleted vehicle should return 404
        mockMvc.perform(get("/api/vehicles/" + secondId)
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateVehicleShouldUpdateFieldsAndDefaultFlag() throws Exception {
        long firstId = createVehicleViaApi(
                userAToken, "Mahindra", "XUV400", "KA03EV1010", 2023, "39.40", ConnectorType.CCS2, true);
        long secondId = createVehicleViaApi(
                userAToken, "Kia", "EV6", "KA03EV2020", 2024, "77.40", ConnectorType.CCS2, false);

        Map<String, Object> updateRequest = Map.of(
                "make", "Kia",
                "model", "EV6 GT-Line",
                "registrationNumber", "KA03EV2020",
                "year", Year.now().getValue() + 1,
                "batteryCapacityKwh", new BigDecimal("77.40"),
                "connectorType", "CCS2",
                "isDefault", true
        );

        mockMvc.perform(put("/api/vehicles/" + secondId)
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.model").value("EV6 GT-Line"))
                .andExpect(jsonPath("$.isDefault").value(true));

        mockMvc.perform(get("/api/vehicles/" + firstId)
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isDefault").value(false));
    }

    @Test
    void strictVehicleOwnershipAndSeparateAdminAccessShouldBeEnforced() throws Exception {
        long vehicleAId = createVehicleViaApi(
                userAToken, "Volvo", "XC40 Recharge", "TN09EV9999", 2024, "78.00", ConnectorType.CCS2, true);
        long vehicleBId = createVehicleViaApi(
                userBToken, "BYD", "Seal", "TN09EV8888", 2025, "82.56", ConnectorType.CCS2, true);

        // User A can access their own vehicle and only sees their own active vehicles
        mockMvc.perform(get("/api/vehicles/" + vehicleAId)
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(userAId))
                .andExpect(jsonPath("$.registrationNumber").value("TN09EV9999"));

        mockMvc.perform(get("/api/vehicles")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(vehicleAId));

        // User B can access their own vehicle and only sees their own active vehicles
        mockMvc.perform(get("/api/vehicles/" + vehicleBId)
                        .header("Authorization", "Bearer " + userBToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(userBId))
                .andExpect(jsonPath("$.registrationNumber").value("TN09EV8888"));

        mockMvc.perform(get("/api/vehicles")
                        .header("Authorization", "Bearer " + userBToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(vehicleBId));

        // User A cannot access User B's vehicle (returns 404 Not Found)
        mockMvc.perform(get("/api/vehicles/" + vehicleBId)
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        // User B cannot access User A's vehicle (returns 404 Not Found)
        mockMvc.perform(get("/api/vehicles/" + vehicleAId)
                        .header("Authorization", "Bearer " + userBToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        // Cross-user update, set-default, and delete are denied (returns 404 Not Found)
        Map<String, Object> updatePayload = Map.of(
                "make", "Hacked",
                "model", "EV",
                "registrationNumber", "TN09EV9999",
                "year", 2024,
                "batteryCapacityKwh", new BigDecimal("50.00"),
                "connectorType", "TYPE_2"
        );

        mockMvc.perform(put("/api/vehicles/" + vehicleAId)
                        .header("Authorization", "Bearer " + userBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatePayload)))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/vehicles/" + vehicleAId + "/default")
                        .header("Authorization", "Bearer " + userBToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/vehicles/" + vehicleAId)
                        .header("Authorization", "Bearer " + userBToken))
                .andExpect(status().isNotFound());

        // Verify Vehicle A was not modified or deleted by User B
        Vehicle intactVehicleA = vehicleRepository.findById(vehicleAId).orElseThrow();
        assertThat(intactVehicleA.getMake()).isEqualTo("Volvo");
        assertThat(intactVehicleA.getActive()).isTrue();

        // Even an ADMIN calling the user-scoped endpoint cannot read another user's vehicle
        mockMvc.perform(get("/api/vehicles/" + vehicleBId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());

        // Regular users cannot access separate ADMIN vehicle endpoints; ADMIN can
        mockMvc.perform(get("/api/admin/vehicles")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/vehicles/" + vehicleBId)
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/vehicles")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api/admin/vehicles/" + vehicleBId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registrationNumber").value("TN09EV8888"));
    }

    private long createVehicleViaApi(
            String token,
            String make,
            String model,
            String regNumber,
            int year,
            String capacity,
            ConnectorType connectorType,
            boolean isDefault) throws Exception {

        Map<String, Object> payload = Map.of(
                "make", make,
                "model", model,
                "registrationNumber", regNumber,
                "year", year,
                "batteryCapacityKwh", new BigDecimal(capacity),
                "connectorType", connectorType.name(),
                "isDefault", isDefault
        );

        MvcResult result = mockMvc.perform(post("/api/vehicles")
                        .header("Authorization", "Bearer " + token)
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
