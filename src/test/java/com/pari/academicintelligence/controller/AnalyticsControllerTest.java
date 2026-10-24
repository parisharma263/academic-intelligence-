package com.pari.academicintelligence.controller;

import com.pari.academicintelligence.dto.AnalyticsOverviewResponse;
import com.pari.academicintelligence.dto.CorrelationResponse;
import com.pari.academicintelligence.dto.EarlyWarningStudentResponse;
import com.pari.academicintelligence.dto.WeakSubjectResponse;
import com.pari.academicintelligence.service.AnalyticsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AnalyticsControllerTest {

    private MockMvc mockMvc;

    @Mock
    private AnalyticsService analyticsService;

    @InjectMocks
    private AnalyticsController analyticsController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(analyticsController).build();
    }

    @Test
    void getWeakSubjects_Success_ReturnsList() throws Exception {
        WeakSubjectResponse weak = WeakSubjectResponse.builder()
                .subjectCode("CS303")
                .subjectName("Operating Systems")
                .marks(42.0)
                .grade("F")
                .weaknessSeverity("CRITICAL")
                .recommendedAction("Attend remedial tutoring")
                .build();

        when(analyticsService.getWeakSubjects("2310992323")).thenReturn(List.of(weak));

        mockMvc.perform(get("/api/analytics/weak-subjects/2310992323"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].subjectCode").value("CS303"))
                .andExpect(jsonPath("$[0].weaknessSeverity").value("CRITICAL"));
    }

    @Test
    void getAttendanceCorrelation_Success_ReturnsCorrelation() throws Exception {
        CorrelationResponse corr = CorrelationResponse.builder()
                .pearsonCorrelation(0.78)
                .correlationInterpretation("Strong positive correlation")
                .sampleSize(12)
                .dataPoints(Collections.emptyList())
                .build();

        when(analyticsService.getAttendancePerformanceCorrelation()).thenReturn(corr);

        mockMvc.perform(get("/api/analytics/correlation"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pearsonCorrelation").value(0.78))
                .andExpect(jsonPath("$.sampleSize").value(12));
    }

    @Test
    void getEarlyWarningQueue_Success_ReturnsQueue() throws Exception {
        EarlyWarningStudentResponse atRisk = EarlyWarningStudentResponse.builder()
                .studentId("2310992323")
                .name("Vivek Kumar")
                .riskLevel("HIGH")
                .dropoutRisk(0.78)
                .build();

        when(analyticsService.getEarlyWarningQueue(isNull(), isNull(), isNull())).thenReturn(List.of(atRisk));

        mockMvc.perform(get("/api/analytics/early-warning-queue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentId").value("2310992323"))
                .andExpect(jsonPath("$[0].riskLevel").value("HIGH"));
    }

    @Test
    void getInstitutionalOverview_Success_ReturnsOverview() throws Exception {
        AnalyticsOverviewResponse overview = AnalyticsOverviewResponse.builder()
                .totalStudents(12L)
                .averageCgpa(7.85)
                .averageAttendance(81.5)
                .highRiskCount(2L)
                .moderateRiskCount(3L)
                .lowRiskCount(7L)
                .build();

        when(analyticsService.getInstitutionalOverview()).thenReturn(overview);

        mockMvc.perform(get("/api/analytics/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStudents").value(12))
                .andExpect(jsonPath("$.averageCgpa").value(7.85))
                .andExpect(jsonPath("$.highRiskCount").value(2));
    }
}
