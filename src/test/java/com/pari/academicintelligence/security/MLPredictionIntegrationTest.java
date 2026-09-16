package com.pari.academicintelligence.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pari.academicintelligence.dto.MLPredictionRequest;
import com.pari.academicintelligence.dto.MLPredictionResponse;
import com.pari.academicintelligence.entity.Role;
import com.pari.academicintelligence.entity.User;
import com.pari.academicintelligence.repository.UserRepository;
import com.pari.academicintelligence.service.MLClientService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class MLPredictionIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private UserRepository userRepository;

    @MockitoBean
    private MLClientService mlClientService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private MLPredictionRequest validRequest;
    private MLPredictionResponse sampleResponse;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();

        userRepository.deleteAll();
        userRepository.save(User.builder()
                .username("teststudent")
                .email("teststudent@example.com")
                .password("password")
                .role(Role.STUDENT)
                .build());

        validRequest = MLPredictionRequest.builder()
                .studentId("STU1001")
                .currentCgpa(8.5)
                .attendancePercentage(92.0)
                .backlogCount(0)
                .semester(5)
                .build();

        sampleResponse = MLPredictionResponse.builder()
                .studentId("STU1001")
                .dropoutRisk(0.05)
                .placementProbability(0.92)
                .riskLevel("LOW")
                .recommendation("Maintain high attendance")
                .build();
    }

    @Test
    void predictEndpoint_WithoutJwt_Returns401Unauthorized() throws Exception {
        mockMvc.perform(post("/api/predictions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void predictEndpoint_WithValidJwt_Returns200OK() throws Exception {
        when(mlClientService.predict(any(MLPredictionRequest.class))).thenReturn(sampleResponse);

        String validToken = jwtTokenProvider.generateTokenFromUsernameAndRole("teststudent", "STUDENT");

        mockMvc.perform(post("/api/predictions")
                        .header("Authorization", "Bearer " + validToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentId").value("STU1001"))
                .andExpect(jsonPath("$.riskLevel").value("LOW"));
    }

    @Test
    void predictEndpoint_WithInvalidJwt_Returns401Unauthorized() throws Exception {
        mockMvc.perform(post("/api/predictions")
                        .header("Authorization", "Bearer invalid.token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isUnauthorized());
    }
}
