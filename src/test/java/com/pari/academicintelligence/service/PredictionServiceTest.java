package com.pari.academicintelligence.service;

import com.pari.academicintelligence.dto.MLPredictionRequest;
import com.pari.academicintelligence.dto.MLPredictionResponse;
import com.pari.academicintelligence.dto.PredictionHistoryResponse;
import com.pari.academicintelligence.entity.PredictionHistory;
import com.pari.academicintelligence.entity.Student;
import com.pari.academicintelligence.exception.InsufficientAcademicDataException;
import com.pari.academicintelligence.exception.MLServiceException;
import com.pari.academicintelligence.exception.StudentNotFoundException;
import com.pari.academicintelligence.repository.PredictionHistoryRepository;
import com.pari.academicintelligence.security.StudentAccessValidator;
import com.pari.academicintelligence.service.impl.PredictionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PredictionServiceTest {

    @Mock
    private StudentAccessValidator studentAccessValidator;

    @Mock
    private MLFeatureBuilderService mlFeatureBuilderService;

    @Mock
    private MLClientService mlClientService;

    @Mock
    private PredictionHistoryRepository predictionHistoryRepository;

    @InjectMocks
    private PredictionServiceImpl predictionService;

    private Student student;
    private MLPredictionRequest featureRequest;
    private MLPredictionResponse mlResponse;

    @BeforeEach
    void setUp() {
        student = Student.builder()
                .id(1L)
                .studentId("STU1001")
                .name("Alice")
                .email("alice@university.edu")
                .semester(5)
                .currentCgpa(8.5)
                .build();

        featureRequest = MLPredictionRequest.builder()
                .studentId("STU1001")
                .currentCgpa(8.5)
                .attendancePercentage(90.0)
                .backlogCount(1)
                .semester(5)
                .totalCredits(24)
                .earnedCredits(22)
                .averageSubjectMarks(80.0)
                .build();

        mlResponse = MLPredictionResponse.builder()
                .studentId("STU1001")
                .dropoutRisk(0.15)
                .placementProbability(0.85)
                .riskLevel("MEDIUM")
                .recommendation("Improve attendance and clear backlogs")
                .build();
    }

    @Test
    void generatePrediction_Success_ReturnsMlResponseAndSavesHistory() {
        when(studentAccessValidator.findStudentAndVerifyAccess("STU1001")).thenReturn(student);
        when(mlFeatureBuilderService.buildFeatures("STU1001")).thenReturn(featureRequest);
        when(mlClientService.predict(featureRequest)).thenReturn(mlResponse);
        when(predictionHistoryRepository.save(any(PredictionHistory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        MLPredictionResponse result = predictionService.generatePrediction("STU1001");

        assertSame(mlResponse, result);
        assertEquals(0.15, result.getDropoutRisk());
        assertEquals(0.85, result.getPlacementProbability());
        assertEquals("MEDIUM", result.getRiskLevel());
        assertEquals("Improve attendance and clear backlogs", result.getRecommendation());

        verify(studentAccessValidator).findStudentAndVerifyAccess("STU1001");
        verify(mlFeatureBuilderService).buildFeatures("STU1001");
        verify(mlClientService, times(1)).predict(featureRequest);

        ArgumentCaptor<PredictionHistory> historyCaptor = ArgumentCaptor.forClass(PredictionHistory.class);
        verify(predictionHistoryRepository, times(1)).save(historyCaptor.capture());

        PredictionHistory saved = historyCaptor.getValue();
        assertEquals(student, saved.getStudent());
        assertEquals(0.15, saved.getDropoutRisk());
        assertEquals(0.85, saved.getPlacementProbability());
        assertEquals("MEDIUM", saved.getRiskLevel());
        assertEquals("Improve attendance and clear backlogs", saved.getRecommendation());
    }

    @Test
    void generatePrediction_VerifiesStudentAccess() {
        when(studentAccessValidator.findStudentAndVerifyAccess("STU1001")).thenReturn(student);
        when(mlFeatureBuilderService.buildFeatures("STU1001")).thenReturn(featureRequest);
        when(mlClientService.predict(featureRequest)).thenReturn(mlResponse);
        when(predictionHistoryRepository.save(any(PredictionHistory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        predictionService.generatePrediction("STU1001");

        verify(studentAccessValidator, times(1)).findStudentAndVerifyAccess("STU1001");
        verify(studentAccessValidator, never()).findStudentByIdentifier(anyString());
    }

    @Test
    void generatePrediction_CallsFeatureBuilder() {
        when(studentAccessValidator.findStudentAndVerifyAccess("STU1001")).thenReturn(student);
        when(mlFeatureBuilderService.buildFeatures("STU1001")).thenReturn(featureRequest);
        when(mlClientService.predict(featureRequest)).thenReturn(mlResponse);
        when(predictionHistoryRepository.save(any(PredictionHistory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        predictionService.generatePrediction("STU1001");

        verify(mlFeatureBuilderService, times(1)).buildFeatures("STU1001");
    }

    @Test
    void generatePrediction_CallsMlClientExactlyOnce() {
        when(studentAccessValidator.findStudentAndVerifyAccess("STU1001")).thenReturn(student);
        when(mlFeatureBuilderService.buildFeatures("STU1001")).thenReturn(featureRequest);
        when(mlClientService.predict(featureRequest)).thenReturn(mlResponse);
        when(predictionHistoryRepository.save(any(PredictionHistory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        predictionService.generatePrediction("STU1001");

        verify(mlClientService, times(1)).predict(featureRequest);
    }

    @Test
    void generatePrediction_StudentNotFound_PropagatesAndDoesNotSave() {
        when(studentAccessValidator.findStudentAndVerifyAccess("MISSING"))
                .thenThrow(new StudentNotFoundException("Student not found with studentId: MISSING"));

        assertThrows(StudentNotFoundException.class,
                () -> predictionService.generatePrediction("MISSING"));

        verifyNoInteractions(mlFeatureBuilderService, mlClientService, predictionHistoryRepository);
    }

    @Test
    void generatePrediction_AccessDenied_PropagatesAndDoesNotSave() {
        when(studentAccessValidator.findStudentAndVerifyAccess("STU1001"))
                .thenThrow(new AccessDeniedException("You are not authorized to access or modify this student's data"));

        assertThrows(AccessDeniedException.class,
                () -> predictionService.generatePrediction("STU1001"));

        verifyNoInteractions(mlFeatureBuilderService, mlClientService, predictionHistoryRepository);
    }

    @Test
    void generatePrediction_InsufficientAcademicData_DoesNotCallMlOrSave() {
        when(studentAccessValidator.findStudentAndVerifyAccess("STU1001")).thenReturn(student);
        when(mlFeatureBuilderService.buildFeatures("STU1001"))
                .thenThrow(new InsufficientAcademicDataException("No attendance data available"));

        assertThrows(InsufficientAcademicDataException.class,
                () -> predictionService.generatePrediction("STU1001"));

        verify(mlFeatureBuilderService).buildFeatures("STU1001");
        verifyNoInteractions(mlClientService);
        verify(predictionHistoryRepository, never()).save(any());
    }

    @Test
    void generatePrediction_MlServiceException_DoesNotSaveHistory() {
        when(studentAccessValidator.findStudentAndVerifyAccess("STU1001")).thenReturn(student);
        when(mlFeatureBuilderService.buildFeatures("STU1001")).thenReturn(featureRequest);
        when(mlClientService.predict(featureRequest))
                .thenThrow(new MLServiceException("Unable to process prediction request with ML microservice"));

        assertThrows(MLServiceException.class,
                () -> predictionService.generatePrediction("STU1001"));

        verify(mlClientService, times(1)).predict(featureRequest);
        verify(predictionHistoryRepository, never()).save(any());
    }

    @Test
    void generatePrediction_EmptyMlResponse_DoesNotSaveHistory() {
        when(studentAccessValidator.findStudentAndVerifyAccess("STU1001")).thenReturn(student);
        when(mlFeatureBuilderService.buildFeatures("STU1001")).thenReturn(featureRequest);
        when(mlClientService.predict(featureRequest))
                .thenThrow(new MLServiceException("Received empty response from ML service"));

        assertThrows(MLServiceException.class,
                () -> predictionService.generatePrediction("STU1001"));

        verify(predictionHistoryRepository, never()).save(any());
    }

    @Test
    void getPredictionHistory_Success_MapsLatestRecords() {
        when(studentAccessValidator.findStudentAndVerifyAccess("STU1001")).thenReturn(student);
        LocalDateTime newer = LocalDateTime.of(2026, 3, 1, 10, 0);
        LocalDateTime older = LocalDateTime.of(2026, 2, 1, 10, 0);
        when(predictionHistoryRepository.findTop5ByStudentIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(
                PredictionHistory.builder()
                        .student(student)
                        .dropoutRisk(0.1)
                        .placementProbability(0.9)
                        .riskLevel("LOW")
                        .recommendation("Keep going")
                        .createdAt(newer)
                        .build(),
                PredictionHistory.builder()
                        .student(student)
                        .dropoutRisk(0.2)
                        .placementProbability(0.8)
                        .riskLevel("MEDIUM")
                        .recommendation("Improve")
                        .createdAt(older)
                        .build()
        ));

        List<PredictionHistoryResponse> history = predictionService.getPredictionHistory("STU1001");

        assertEquals(2, history.size());
        assertEquals("STU1001", history.get(0).getStudentId());
        assertEquals("LOW", history.get(0).getRiskLevel());
        assertEquals(newer, history.get(0).getCreatedAt());
        assertEquals("MEDIUM", history.get(1).getRiskLevel());
        verify(studentAccessValidator).findStudentAndVerifyAccess("STU1001");
        verify(predictionHistoryRepository).findTop5ByStudentIdOrderByCreatedAtDesc(1L);
        verifyNoInteractions(mlFeatureBuilderService, mlClientService);
    }

    @Test
    void getPredictionHistory_Empty_ReturnsEmptyList() {
        when(studentAccessValidator.findStudentAndVerifyAccess("STU1001")).thenReturn(student);
        when(predictionHistoryRepository.findTop5ByStudentIdOrderByCreatedAtDesc(1L))
                .thenReturn(Collections.emptyList());

        List<PredictionHistoryResponse> history = predictionService.getPredictionHistory("STU1001");

        assertNotNull(history);
        assertTrue(history.isEmpty());
    }

    @Test
    void getPredictionHistory_AccessDenied_Propagates() {
        when(studentAccessValidator.findStudentAndVerifyAccess("STU1001"))
                .thenThrow(new AccessDeniedException("You are not authorized to access or modify this student's data"));

        assertThrows(AccessDeniedException.class,
                () -> predictionService.getPredictionHistory("STU1001"));

        verify(predictionHistoryRepository, never()).findTop5ByStudentIdOrderByCreatedAtDesc(any());
    }

    @Test
    void generatePredictionWithFallback_MatchingFeatureHash_ReturnsCachedSnapshotWithoutMutatingDb() {
        String expectedHash = PredictionServiceImpl.computeFeatureHash(featureRequest);
        PredictionHistory existingSnapshot = PredictionHistory.builder()
                .student(student)
                .dropoutRisk(0.18)
                .placementProbability(0.84)
                .riskLevel("LOW")
                .recommendation("Persisted recommendation")
                .modelType("SCIKIT_LEARN_CALIBRATED_ENSEMBLE (2.0.0-calibrated-ensemble)")
                .featureHash(expectedHash)
                .contributingFactors("Factor A || Factor B")
                .build();

        when(studentAccessValidator.findStudentAndVerifyAccess("STU1001")).thenReturn(student);
        when(mlFeatureBuilderService.buildFeatures("STU1001")).thenReturn(featureRequest);
        when(predictionHistoryRepository.findTop5ByStudentIdOrderByCreatedAtDesc(1L))
                .thenReturn(List.of(existingSnapshot));

        MLPredictionResponse result = predictionService.generatePredictionWithFallback("STU1001");

        assertEquals(0.18, result.getDropoutRisk());
        assertEquals(0.84, result.getPlacementProbability());
        assertEquals("LOW", result.getRiskLevel());
        assertEquals("Persisted recommendation", result.getRecommendation());
        assertEquals(List.of("Factor A", "Factor B"), result.getContributingFactors());

        verifyNoInteractions(mlClientService);
        verify(predictionHistoryRepository, never()).save(any());
    }

    @Test
    void generatePredictionWithFallback_ChangedFeatures_CallsMlAndPersistsNewSnapshot() {
        PredictionHistory staleSnapshot = PredictionHistory.builder()
                .student(student)
                .dropoutRisk(0.50)
                .placementProbability(0.50)
                .riskLevel("MODERATE")
                .featureHash("old-stale-hash")
                .build();

        when(studentAccessValidator.findStudentAndVerifyAccess("STU1001")).thenReturn(student);
        when(mlFeatureBuilderService.buildFeatures("STU1001")).thenReturn(featureRequest);
        when(predictionHistoryRepository.findTop5ByStudentIdOrderByCreatedAtDesc(1L))
                .thenReturn(List.of(staleSnapshot));
        when(mlClientService.predict(featureRequest)).thenReturn(mlResponse);
        when(predictionHistoryRepository.save(any(PredictionHistory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        MLPredictionResponse result = predictionService.generatePredictionWithFallback("STU1001");

        assertEquals(0.15, result.getDropoutRisk());
        assertEquals(0.85, result.getPlacementProbability());
        assertEquals("MODERATE", result.getRiskLevel());
        verify(mlClientService, times(1)).predict(featureRequest);
        verify(predictionHistoryRepository, times(1)).save(any(PredictionHistory.class));
    }
}
