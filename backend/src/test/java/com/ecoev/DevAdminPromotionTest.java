package com.ecoev;

import com.ecoev.config.DevAdminBootstrapConfig;
import com.ecoev.entity.Role;
import com.ecoev.entity.User;
import com.ecoev.repository.ChargingStationRepository;
import com.ecoev.repository.UserRepository;
import com.ecoev.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@TestPropertySource(properties = {
        "app.dev.admin-promotion.enabled=true",
        "app.dev.admin-promotion.email=ganesh.test@example.com"
})
class DevAdminPromotionTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private CommandLineRunner promoteDevAdminRunner;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private ChargingStationRepository chargingStationRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        chargingStationRepository.deleteAll();
        vehicleRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void devRunnerPromotesTargetUserWithoutChangingBcryptPassword() throws Exception {
        assertThat(applicationContext.getBeansOfType(DevAdminBootstrapConfig.class)).hasSize(1);

        String rawPassword = "GaneshPassword123!";
        String initialHash = passwordEncoder.encode(rawPassword);

        userRepository.save(User.builder()
                .name("Ganesh Test")
                .email("ganesh.test@example.com")
                .password(initialHash)
                .role(Role.USER)
                .active(true)
                .build());

        userRepository.save(User.builder()
                .name("Other User")
                .email("other.user@example.com")
                .password(passwordEncoder.encode("OtherPassword123!"))
                .role(Role.USER)
                .active(true)
                .build());

        promoteDevAdminRunner.run();

        User promoted = userRepository.findByEmail("ganesh.test@example.com").orElseThrow();
        assertThat(promoted.getRole()).isEqualTo(Role.ADMIN);
        assertThat(promoted.getPassword()).isEqualTo(initialHash);
        assertThat(passwordEncoder.matches(rawPassword, promoted.getPassword())).isTrue();

        User untouched = userRepository.findByEmail("other.user@example.com").orElseThrow();
        assertThat(untouched.getRole()).isEqualTo(Role.USER);

        // Promoted user logs in with original password and receives ADMIN role + working JWT
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "ganesh.test@example.com",
                                "password", rawPassword
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        String adminToken = objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .get("token")
                .asString();

        mockMvc.perform(get("/api/admin/stations")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // Non-promoted user remains USER and is denied ADMIN access
        MvcResult otherLogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "other.user@example.com",
                                "password", "OtherPassword123!"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("USER"))
                .andReturn();

        String otherToken = objectMapper.readTree(otherLogin.getResponse().getContentAsString())
                .get("token")
                .asString();

        mockMvc.perform(get("/api/admin/stations")
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isForbidden());
    }
}
