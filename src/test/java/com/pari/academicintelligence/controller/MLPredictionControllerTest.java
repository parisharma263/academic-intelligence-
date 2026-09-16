package com.pari.academicintelligence.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pari.academicintelligence.dto.MLPredictionRequest;
import com.pari.academicintelligence.dto.MLPredictionResponse;
import com.pari.academicintelligence.dto.PredictionHistoryResponse;
import com.pari.academicintelligence.exception.GlobalExceptionHandler;
import com.pari.academicintelligence.exception.MLServiceException;
import com.pari.academicintelligence.exception.StudentNotFoundException;
import com.pari.academicintelligence.service.MLClientService;
import com.pari.academicintelligence.service.PredictionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class MLPredictionControllerTest {

    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Mock
    private MLClientService mlClientService;

    @Mock
    private PredictionService predictionService;

    @InjectMocks
    private MLPredictionController mlPredictionController;

    private MLPredictionRequest validRequest;
    private MLPredictionResponse sampleResponse;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(mlPredictionController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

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
                .recommendation("Maintain high attendance and focus on advanced projects.")
                .build();
    }

    @Test
    void generatePrediction_Success_Returns200OK() throws Exception {
        when(mlClientService.predict(any(MLPredictionRequest.class))).thenReturn(sampleResponse);

        mockMvc.perform(post("/api/predictions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentId").value("STU1001"))
                .andExpect(jsonPath("$.dropoutRisk").value(0.05))
                .andExpect(jsonPath("$.placementProbability").value(0.92))
                .andExpect(jsonPath("$.riskLevel").value("LOW"))
                .andExpect(jsonPath("$.recommendation").value("Maintain high attendance and focus on advanced projects."));
    }

    @Test
    void generatePrediction_ValidationFailure_BlankStudentId_Returns400BadRequest() throws Exception {
        MLPredictionRequest invalidRequest = MLPredictionRequest.builder()
                .studentId("")
                .currentCgpa(8.5)
                .attendancePercentage(90.0)
                .backlogCount(0)
                .semester(5)
                .build();

        mockMvc.perform(post("/api/predictions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.studentId").value("Student ID is required"));
    }

    @Test
    void generatePrediction_ValidationFailure_CgpaOutOfRange_Returns400BadRequest() throws Exception {
        MLPredictionRequest invalidRequest = MLPredictionRequest.builder()
                .studentId("STU1001")
                .currentCgpa(11.5)
                .attendancePercentage(90.0)
                .backlogCount(0)
                .semester(5)
                .build();

        mockMvc.perform(post("/api/predictions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.currentCgpa").value("CGPA cannot exceed 10.0"));
    }

    @Test
    void generatePrediction_ValidationFailure_NegativeBacklogs_Returns400BadRequest() throws Exception {
        MLPredictionRequest invalidRequest = MLPredictionRequest.builder()
                .studentId("STU1001")
                .currentCgpa(7.0)
                .attendancePercentage(80.0)
                .backlogCount(-1)
                .semester(4)
                .build();

        mockMvc.perform(post("/api/predictions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.backlogCount").value("Backlog count cannot be negative"));
    }

    @Test
    void generatePrediction_MLServiceException_Returns502BadGateway() throws Exception {
        when(mlClientService.predict(any(MLPredictionRequest.class)))
                .thenThrow(new MLServiceException("Unable to process prediction request with ML microservice"));

        mockMvc.perform(post("/api/predictions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.message").value("ML prediction service is currently unavailable"));
    }

    @Test
    void getPredictionForStudent_Success_Returns200OK() throws Exception {
        when(predictionService.generatePrediction("STU1001")).thenReturn(sampleResponse);

        mockMvc.perform(get("/api/predictions/STU1001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentId").value("STU1001"))
                .andExpect(jsonPath("$.riskLevel").value("LOW"));
    }

    @Test
    void getPredictionForStudent_StudentNotFound_Returns404() throws Exception {
        when(predictionService.generatePrediction("MISSING"))
                .thenThrow(new StudentNotFoundException("Student not found with studentId: MISSING"));

        mockMvc.perform(get("/api/predictions/MISSING"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void getPredictionForStudent_AccessDenied_Returns403() throws Exception {
        when(predictionService.generatePrediction("STU1002"))
                .thenThrow(new AccessDeniedException("You are not authorized to access or modify this student's data"));

        mockMvc.perform(get("/api/predictions/STU1002"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void getPredictionForStudent_MlServiceException_Returns502() throws Exception {
        when(predictionService.generatePrediction("STU1001"))
                .thenThrow(new MLServiceException("Unable to process prediction request with ML microservice"));

        mockMvc.perform(get("/api/predictions/STU1001"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502));
    }

    @Test
    void getPredictionHistory_Success_ReturnsList() throws Exception {
        when(predictionService.getPredictionHistory("STU1001")).thenReturn(List.of(
                PredictionHistoryResponse.builder()
                        .studentId("STU1001")
                        .dropoutRisk(0.05)
                        .placementProbability(0.92)
                        .riskLevel("LOW")
                        .recommendation("Keep going")
                        .createdAt(LocalDateTime.of(2026, 3, 1, 12, 0))
                        .build()
        ));

        mockMvc.perform(get("/api/predictions/STU1001/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentId").value("STU1001"))
                .andExpect(jsonPath("$[0].riskLevel").value("LOW"))
                .andExpect(jsonPath("$[0].createdAt").exists());
    }

    @Test
    void getPredictionHistory_Empty_ReturnsEmptyList() throws Exception {
        when(predictionService.getPredictionHistory("STU1001")).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/predictions/STU1001/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }
}
