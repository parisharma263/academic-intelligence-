package com.pari.academicintelligence.repository;

import com.pari.academicintelligence.entity.PredictionHistory;
import com.pari.academicintelligence.entity.Student;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class PredictionHistoryRepositoryTest {

    @Autowired
    private PredictionHistoryRepository predictionHistoryRepository;

    @Autowired
    private StudentRepository studentRepository;

    private Student student;

    @BeforeEach
    void setUp() {
        student = studentRepository.save(Student.builder()
                .studentId("STU-PRED-1001")
                .name("Prediction Test Student")
                .email("pred-test@university.edu")
                .department("CS")
                .semester(5)
                .currentCgpa(8.2)
                .build());
    }

    @Test
    void save_PersistsPredictionHistoryWithStudentAndCreatedAt() {
        PredictionHistory history = PredictionHistory.builder()
                .student(student)
                .dropoutRisk(0.12)
                .placementProbability(0.88)
                .riskLevel("LOW")
                .recommendation("Keep attendance above 85%")
                .build();

        PredictionHistory saved = predictionHistoryRepository.saveAndFlush(history);

        assertNotNull(saved.getId());
        assertNotNull(saved.getCreatedAt());
        assertEquals(student.getId(), saved.getStudent().getId());
        assertEquals(0.12, saved.getDropoutRisk());
        assertEquals(0.88, saved.getPlacementProbability());
        assertEquals("LOW", saved.getRiskLevel());
        assertEquals("Keep attendance above 85%", saved.getRecommendation());
    }

    @Test
    void findTop5ByStudentIdOrderByCreatedAtDesc_ReturnsLatestFiveDescending() {
        LocalDateTime base = LocalDateTime.of(2026, 1, 1, 10, 0);

        for (int i = 1; i <= 7; i++) {
            predictionHistoryRepository.save(PredictionHistory.builder()
                    .student(student)
                    .dropoutRisk(0.1 * i)
                    .placementProbability(0.9)
                    .riskLevel("LEVEL-" + i)
                    .recommendation("Rec-" + i)
                    .createdAt(base.plusHours(i))
                    .build());
        }
        predictionHistoryRepository.flush();

        List<PredictionHistory> latest = predictionHistoryRepository
                .findTop5ByStudentIdOrderByCreatedAtDesc(student.getId());

        assertEquals(5, latest.size());
        assertEquals("LEVEL-7", latest.get(0).getRiskLevel());
        assertEquals("LEVEL-6", latest.get(1).getRiskLevel());
        assertEquals("LEVEL-5", latest.get(2).getRiskLevel());
        assertEquals("LEVEL-4", latest.get(3).getRiskLevel());
        assertEquals("LEVEL-3", latest.get(4).getRiskLevel());

        for (int i = 0; i < latest.size() - 1; i++) {
            assertTrue(latest.get(i).getCreatedAt().isAfter(latest.get(i + 1).getCreatedAt()));
        }
    }
}
