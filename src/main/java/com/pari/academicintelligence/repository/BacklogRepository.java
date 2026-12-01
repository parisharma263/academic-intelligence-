package com.pari.academicintelligence.repository;

import com.pari.academicintelligence.entity.Backlog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BacklogRepository extends JpaRepository<Backlog, Long> {
    List<Backlog> findByStudentId(Long studentId);
    List<Backlog> findByStudentIdOrderByIdAsc(Long studentId);
    List<Backlog> findByStudentIdAndStatus(Long studentId, String status);
}
