package com.pari.academicintelligence.service.impl;

import com.pari.academicintelligence.dto.MLPredictionRequest;
import com.pari.academicintelligence.dto.MLPredictionResponse;
import com.pari.academicintelligence.dto.PredictionHistoryResponse;
import com.pari.academicintelligence.entity.PredictionHistory;
import com.pari.academicintelligence.entity.Student;
import com.pari.academicintelligence.repository.PredictionHistoryRepository;
import com.pari.academicintelligence.security.StudentAccessValidator;
import com.pari.academicintelligence.service.MLClientService;
import com.pari.academicintelligence.service.MLFeatureBuilderService;
import com.pari.academicintelligence.service.PredictionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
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
    @Transactional(readOnly = true)
    public List<PredictionHistoryResponse> getPredictionHistory(String studentId) {
        Student student = studentAccessValidator.findStudentAndVerifyAccess(studentId);
        return predictionHistoryRepository.findTop5ByStudentIdOrderByCreatedAtDesc(student.getId())
                .stream()
                .map(history -> mapToHistoryResponse(history, student.getStudentId()))
                .toList();
    }

    private PredictionHistoryResponse mapToHistoryResponse(PredictionHistory history, String businessStudentId) {
        return PredictionHistoryResponse.builder()
                .studentId(businessStudentId)
                .dropoutRisk(history.getDropoutRisk())
                .placementProbability(history.getPlacementProbability())
                .riskLevel(history.getRiskLevel())
                .recommendation(history.getRecommendation())
                .createdAt(history.getCreatedAt())
                .build();
    }
}
