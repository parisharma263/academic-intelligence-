package com.pari.academicintelligence.repository;

import com.pari.academicintelligence.entity.PredictionHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PredictionHistoryRepository extends JpaRepository<PredictionHistory, Long> {
    List<PredictionHistory> findTop5ByStudentIdOrderByCreatedAtDesc(Long studentId);
}
