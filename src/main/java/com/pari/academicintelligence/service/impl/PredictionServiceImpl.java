package com.pari.academicintelligence.service.impl;

import com.pari.academicintelligence.dto.MLPredictionRequest;
import com.pari.academicintelligence.dto.MLPredictionResponse;
import com.pari.academicintelligence.dto.PredictionHistoryResponse;
import com.pari.academicintelligence.entity.PredictionHistory;
import com.pari.academicintelligence.entity.Student;
import com.pari.academicintelligence.exception.MLServiceException;
import com.pari.academicintelligence.repository.PredictionHistoryRepository;
import com.pari.academicintelligence.security.StudentAccessValidator;
import com.pari.academicintelligence.service.MLClientService;
import com.pari.academicintelligence.service.MLFeatureBuilderService;
import com.pari.academicintelligence.service.PredictionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class PredictionServiceImpl implements PredictionService {

    private final StudentAccessValidator studentAccessValidator;
    private final MLFeatureBuilderService mlFeatureBuilderService;
    private final MLClientService mlClientService;
    private final PredictionHistoryRepository predictionHistoryRepository;

    @Override
    public MLPredictionResponse generatePrediction(String studentId) {
        Student student = studentAccessValidator.findStudentAndVerifyAccess(studentId);
        MLPredictionRequest request = mlFeatureBuilderService.buildFeatures(studentId);
        MLPredictionResponse response = mlClientService.predict(request);

        if (response.getModelType() == null) {
            response.setModelType("PYTHON_SCIKIT_LEARN_MICROSERVICE");
        }

        PredictionHistory history = PredictionHistory.builder()
                .student(student)
                .dropoutRisk(response.getDropoutRisk())
                .placementProbability(response.getPlacementProbability())
                .riskLevel(response.getRiskLevel())
                .recommendation(response.getRecommendation())
                .build();
        predictionHistoryRepository.save(history);

        return response;
    }

    @Override
    public MLPredictionResponse generatePredictionWithFallback(String studentId) {
        try {
            return generatePrediction(studentId);
        } catch (MLServiceException ex) {
            log.info("ML Microservice unavailable ({}); activating internal heuristic prediction engine for student {}", ex.getMessage(), studentId);
            Student student = studentAccessValidator.findStudentAndVerifyAccess(studentId);
            MLPredictionRequest request = mlFeatureBuilderService.buildFeatures(studentId);
            MLPredictionResponse fallback = computeHeuristicPrediction(request);

            PredictionHistory history = PredictionHistory.builder()
                    .student(student)
                    .dropoutRisk(fallback.getDropoutRisk())
                    .placementProbability(fallback.getPlacementProbability())
                    .riskLevel(fallback.getRiskLevel())
                    .recommendation(fallback.getRecommendation())
                    .build();
            predictionHistoryRepository.save(history);

            return fallback;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<PredictionHistoryResponse> getPredictionHistory(String studentId) {
        Student student = studentAccessValidator.findStudentAndVerifyAccess(studentId);
        List<PredictionHistory> list = predictionHistoryRepository.findTop5ByStudentIdOrderByCreatedAtDesc(student.getId());
        List<PredictionHistoryResponse> dtos = new ArrayList<>();
        for (PredictionHistory ph : list) {
            dtos.add(PredictionHistoryResponse.builder()
                    .studentId(studentId)
                    .dropoutRisk(ph.getDropoutRisk())
                    .placementProbability(ph.getPlacementProbability())
                    .riskLevel(ph.getRiskLevel())
                    .recommendation(ph.getRecommendation())
                    .createdAt(ph.getCreatedAt())
                    .build());
        }
        return dtos;
    }

    @Override
    public MLPredictionResponse computeHeuristicPrediction(MLPredictionRequest req) {
        double attendance = req.getAttendancePercentage() != null ? req.getAttendancePercentage() : 75.0;
        double cgpa = req.getCurrentCgpa() != null ? req.getCurrentCgpa() : 6.5;
        int backlogs = req.getBacklogCount() != null ? req.getBacklogCount() : 0;
        double marks = req.getAverageSubjectMarks() != null ? req.getAverageSubjectMarks() : 70.0;

        // Dropout risk heuristic (0.0 - 1.0)
        double dropoutScore = 0.05;
        if (attendance < 60) dropoutScore += 0.40;
        else if (attendance < 75) dropoutScore += 0.20;
        if (backlogs > 2) dropoutScore += 0.35;
        else if (backlogs > 0) dropoutScore += 0.15;
        if (cgpa < 5.0) dropoutScore += 0.30;
        else if (cgpa < 6.5) dropoutScore += 0.15;
        dropoutScore = Math.min(0.98, Math.max(0.02, dropoutScore));

        // Placement probability heuristic (0.0 - 1.0)
        double placementScore = 0.10;
        if (cgpa >= 8.5) placementScore += 0.35;
        else if (cgpa >= 7.0) placementScore += 0.25;
        else if (cgpa >= 6.0) placementScore += 0.10;

        if (marks >= 80) placementScore += 0.25;
        else if (marks >= 65) placementScore += 0.15;

        if (backlogs > 0) placementScore -= (backlogs * 0.12);
        placementScore = Math.min(0.99, Math.max(0.01, placementScore));

        String riskLevel;
        String recommendation;
        List<String> factors = new ArrayList<>();

        if (dropoutScore >= 0.50) {
            riskLevel = "CRITICAL";
            recommendation = "Immediate academic mentoring required. Urgent remediation needed for attendance & backlog clearance.";
            if (attendance < 75) factors.add("Attendance below 75% threshold (" + String.format("%.1f%%", attendance) + ")");
            if (backlogs > 0) factors.add("Active academic backlogs: " + backlogs);
            if (cgpa < 6.0) factors.add("Low cumulative grade point average: " + String.format("%.2f", cgpa));
        } else if (dropoutScore >= 0.25) {
            riskLevel = "MODERATE";
            recommendation = "Student demonstrates warning signals. Regular progress tracking and tutorial sessions recommended.";
            if (attendance < 80) factors.add("Attendance requires monitoring (" + String.format("%.1f%%", attendance) + ")");
            if (cgpa < 7.0) factors.add("CGPA could be strengthened for competitive placements");
        } else {
            riskLevel = "LOW";
            recommendation = "Consistent academic standing. Encourage advanced technical projects and campus placement readiness.";
            factors.add("Excellent attendance (" + String.format("%.1f%%", attendance) + ")");
            factors.add("Solid CGPA track record (" + String.format("%.2f", cgpa) + ")");
        }

        return MLPredictionResponse.builder()
                .studentId(req.getStudentId())
                .dropoutRisk(Math.round(dropoutScore * 1000.0) / 1000.0)
                .placementProbability(Math.round(placementScore * 1000.0) / 1000.0)
                .riskLevel(riskLevel)
                .recommendation(recommendation)
                .contributingFactors(factors)
                .modelType("HEURISTIC_BACKUP_ENGINE")
                .build();
    }
}
