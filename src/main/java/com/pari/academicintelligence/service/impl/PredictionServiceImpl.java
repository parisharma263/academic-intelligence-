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

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class PredictionServiceImpl implements PredictionService {

    public static final String PREDICTION_MODEL_VERSION = "v2.0";
    private static final String FACTORS_DELIMITER = " || ";
    private static final LocalDateTime SEED_TIMESTAMP = LocalDateTime.of(2026, 10, 1, 10, 0);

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
        String featureHash = computeFeatureHash(request);
        savePredictionHistory(student, response, featureHash, null);
        return response;
    }

    @Override
    public MLPredictionResponse generatePredictionWithFallback(String studentId) {
        Student student = studentAccessValidator.findStudentAndVerifyAccess(studentId);
        return getOrComputeInternal(student, false, null);
    }

    @Override
    public MLPredictionResponse recalculatePredictionWithFallback(String studentId) {
        Student student = studentAccessValidator.findStudentAndVerifyAccess(studentId);
        return getOrComputeInternal(student, true, null);
    }

    @Override
    public MLPredictionResponse ensureSystemPrediction(String studentId, boolean forceRecalculate) {
        Student student = studentAccessValidator.findStudentByIdentifier(studentId);
        return getOrComputeInternal(student, forceRecalculate, forceRecalculate ? null : SEED_TIMESTAMP);
    }

    private MLPredictionResponse getOrComputeInternal(Student student, boolean forceRecalculate, LocalDateTime explicitTimestamp) {
        MLPredictionRequest request = mlFeatureBuilderService.buildFeatures(student.getStudentId());
        String currentFeatureHash = computeFeatureHash(request);

        if (!forceRecalculate) {
            // Integrity Guard: If no academic features changed since last evaluation, return persisted snapshot verbatim.
            List<PredictionHistory> existingHistory = predictionHistoryRepository.findTop5ByStudentIdOrderByCreatedAtDesc(student.getId());
            if (existingHistory != null && !existingHistory.isEmpty()) {
                PredictionHistory latest = existingHistory.get(0);
                if (currentFeatureHash.equals(latest.getFeatureHash())) {
                    return mapHistoryToResponse(student.getStudentId(), latest, request);
                }
            }
        }

        return computeAndPersistPrediction(student, request, currentFeatureHash, explicitTimestamp);
    }

    private MLPredictionResponse computeAndPersistPrediction(
            Student student,
            MLPredictionRequest request,
            String featureHash,
            LocalDateTime explicitTimestamp
    ) {
        MLPredictionResponse response;
        try {
            response = mlClientService.predict(request);
            if (response.getModelType() == null) {
                response.setModelType("SCIKIT_LEARN_CALIBRATED_ENSEMBLE (v2.0)");
            }
            response.setRiskLevel(normalizeRiskTier(response.getRiskLevel(), response.getDropoutRisk()));
        } catch (MLServiceException ex) {
            log.info("ML Microservice unavailable ({}); activating calibrated internal fallback engine for student {}",
                    ex.getMessage(), student.getStudentId());
            response = computeHeuristicPrediction(request);
        }

        savePredictionHistory(student, response, featureHash, explicitTimestamp);
        return response;
    }

    private void savePredictionHistory(
            Student student,
            MLPredictionResponse response,
            String featureHash,
            LocalDateTime explicitTimestamp
    ) {
        String serializedFactors = (response.getContributingFactors() != null && !response.getContributingFactors().isEmpty())
                ? String.join(FACTORS_DELIMITER, response.getContributingFactors())
                : null;

        PredictionHistory history = PredictionHistory.builder()
                .student(student)
                .dropoutRisk(response.getDropoutRisk())
                .placementProbability(response.getPlacementProbability())
                .riskLevel(response.getRiskLevel())
                .recommendation(response.getRecommendation())
                .modelType(response.getModelType())
                .featureHash(featureHash)
                .contributingFactors(serializedFactors)
                .createdAt(explicitTimestamp)
                .build();
        predictionHistoryRepository.save(history);
    }

    private MLPredictionResponse mapHistoryToResponse(String studentBizId, PredictionHistory latest, MLPredictionRequest request) {
        List<String> factors;
        if (latest.getContributingFactors() != null && !latest.getContributingFactors().isBlank()) {
            factors = Arrays.stream(latest.getContributingFactors().split("\\s*\\|\\|\\s*"))
                    .filter(s -> !s.isBlank())
                    .toList();
        } else {
            factors = buildDeterministicFactors(request);
        }

        return MLPredictionResponse.builder()
                .studentId(studentBizId)
                .dropoutRisk(latest.getDropoutRisk())
                .placementProbability(latest.getPlacementProbability())
                .riskLevel(normalizeRiskTier(latest.getRiskLevel(), latest.getDropoutRisk()))
                .recommendation(latest.getRecommendation())
                .modelType(latest.getModelType() != null ? latest.getModelType() : "PERSISTED_ACADEMIC_SNAPSHOT")
                .contributingFactors(factors)
                .build();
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
        double attendance = clamp(req.getAttendancePercentage() != null ? req.getAttendancePercentage() : 75.0, 0.0, 100.0);
        double cgpa = clamp(req.getCurrentCgpa() != null ? req.getCurrentCgpa() : 7.0, 0.0, 10.0);
        int backlogs = Math.max(0, req.getBacklogCount() != null ? req.getBacklogCount() : 0);
        int semester = Math.max(1, req.getSemester() != null ? req.getSemester() : 1);
        int totalCredits = Math.max(1, req.getTotalCredits() != null ? req.getTotalCredits() : semester * 22);
        int earnedCredits = Math.min(totalCredits, Math.max(0, req.getEarnedCredits() != null ? req.getEarnedCredits() : totalCredits));
        double avgMarks = clamp(req.getAverageSubjectMarks() != null ? req.getAverageSubjectMarks() : cgpa * 9.5, 0.0, 100.0);

        double creditRatio = clamp((double) earnedCredits / totalCredits, 0.0, 1.0);
        double attDeficit = Math.max(0.0, 75.0 - attendance);

        double dropoutLogits = 1.25 * (
                -2.25
                + 0.095 * (75.0 - attendance)
                + 0.08 * attDeficit
                + 0.85 * (7.2 - cgpa)
                + 1.75 * backlogs
                + 0.025 * (66.0 - avgMarks)
                + 1.00 * (1.0 - creditRatio)
        );
        double placementLogits = 1.45 * (
                0.55
                + 1.05 * (cgpa - 7.3)
                + 0.04 * (attendance - 76.0)
                - 0.75 * backlogs
                + 0.03 * (avgMarks - 70.0)
                + 0.40 * (creditRatio - 0.90)
        );

        double dropoutScore = Math.round(clamp(1.0 / (1.0 + Math.exp(-dropoutLogits)), 0.02, 0.96) * 100.0) / 100.0;
        double placementScore = Math.round(clamp(1.0 / (1.0 + Math.exp(-placementLogits)), 0.03, 0.97) * 100.0) / 100.0;

        String riskLevel;
        if (dropoutScore > 0.65) {
            riskLevel = "HIGH";
        } else if (dropoutScore > 0.35) {
            riskLevel = "MODERATE";
        } else {
            riskLevel = "LOW";
        }

        List<String> factors = buildDeterministicFactors(req);
        String recommendation;
        if (riskLevel.equals("HIGH")) {
            recommendation = String.format(Locale.US,
                    "Immediate intervention advised: %d backlog(s), %.1f%% attendance, and %.2f CGPA indicate high attrition vulnerability. Schedule faculty mentor review.",
                    backlogs, attendance, cgpa);
        } else if (riskLevel.equals("MODERATE")) {
            recommendation = String.format(Locale.US,
                    "Borderline risk profile: raise attendance above 80%% (currently %.1f%%) and clear active backlog(s) to restore strong placement readiness (%.0f%%).",
                    attendance, placementScore * 100.0);
        } else {
            recommendation = String.format(Locale.US,
                    "Stable academic trajectory with %.0f%% estimated placement readiness. Continue consistent attendance and technical skill certifications.",
                    placementScore * 100.0);
        }

        return MLPredictionResponse.builder()
                .studentId(req.getStudentId())
                .dropoutRisk(dropoutScore)
                .placementProbability(placementScore)
                .riskLevel(riskLevel)
                .recommendation(recommendation)
                .contributingFactors(factors)
                .modelType("CALIBRATED_STATISTICAL_ENGINE (v2.0)")
                .build();
    }

    public static String computeFeatureHash(MLPredictionRequest req) {
        double cgpa = req.getCurrentCgpa() != null ? Math.round(req.getCurrentCgpa() * 100.0) / 100.0 : 0.0;
        double att = req.getAttendancePercentage() != null ? Math.round(req.getAttendancePercentage() * 10.0) / 10.0 : 0.0;
        int bl = req.getBacklogCount() != null ? req.getBacklogCount() : 0;
        int sem = req.getSemester() != null ? req.getSemester() : 1;
        int tc = req.getTotalCredits() != null ? req.getTotalCredits() : sem * 22;
        int ec = req.getEarnedCredits() != null ? req.getEarnedCredits() : tc;
        double marks = req.getAverageSubjectMarks() != null ? Math.round(req.getAverageSubjectMarks() * 10.0) / 10.0 : 0.0;

        String canonical = String.format(Locale.US, "%s|%s|%.2f|%.1f|%d|%d|%d|%d|%.1f",
                PREDICTION_MODEL_VERSION, req.getStudentId(), cgpa, att, bl, sem, tc, ec, marks);
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(canonical.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception e) {
            return canonical;
        }
    }

    private List<String> buildDeterministicFactors(MLPredictionRequest req) {
        double attendance = req.getAttendancePercentage() != null ? req.getAttendancePercentage() : 75.0;
        double cgpa = req.getCurrentCgpa() != null ? req.getCurrentCgpa() : 7.0;
        int backlogs = req.getBacklogCount() != null ? req.getBacklogCount() : 0;
        double avgMarks = req.getAverageSubjectMarks() != null ? req.getAverageSubjectMarks() : cgpa * 9.5;

        List<String> factors = new ArrayList<>();
        if (attendance < 75.0) {
            factors.add(String.format(Locale.US, "Attendance at %.1f%% is below the university 75%% cutoff (increases risk)", attendance));
        } else {
            factors.add(String.format(Locale.US, "Attendance at %.1f%% satisfies the 75%% eligibility requirement (+stability)", attendance));
        }

        if (backlogs > 0) {
            factors.add(backlogs + " active backlog course(s) impacting credit completion & placement eligibility");
        } else {
            factors.add("Zero active backlogs maintained (+placement eligibility)");
        }

        if (cgpa >= 8.0) {
            factors.add(String.format(Locale.US, "Strong CGPA (%.2f) qualifies for premier campus recruitment drives", cgpa));
        } else if (cgpa >= 7.0) {
            factors.add(String.format(Locale.US, "Solid CGPA (%.2f); incremental improvement strengthens top-tier shortlisting", cgpa));
        } else {
            factors.add(String.format(Locale.US, "CGPA (%.2f) is below standard placement cutoffs; academic mentoring advised", cgpa));
        }

        if (avgMarks < 55.0) {
            factors.add(String.format(Locale.US, "Course marks average (%.1f%%) requires targeted subject remediation", avgMarks));
        } else if (avgMarks >= 80.0) {
            factors.add(String.format(Locale.US, "Strong subject mastery (%.1f%% average marks)", avgMarks));
        }
        return factors;
    }

    private String normalizeRiskTier(String riskLevel, Double dropoutRisk) {
        if (riskLevel != null) {
            String upper = riskLevel.trim().toUpperCase();
            if (upper.equals("CRITICAL") || upper.equals("HIGH")) return "HIGH";
            if (upper.equals("MEDIUM") || upper.equals("MODERATE")) return "MODERATE";
            if (upper.equals("LOW")) return "LOW";
        }
        double score = dropoutRisk != null ? dropoutRisk : 0.1;
        if (score > 0.65) return "HIGH";
        if (score > 0.35) return "MODERATE";
        return "LOW";
    }

    private double clamp(double val, double min, double max) {
        return Math.max(min, Math.min(max, val));
    }
}
