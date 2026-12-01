package com.pari.academicintelligence.repository;

import com.pari.academicintelligence.entity.SubjectMark;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SubjectMarkRepository extends JpaRepository<SubjectMark, Long> {
    List<SubjectMark> findByStudentId(Long studentId);
    List<SubjectMark> findByStudentIdOrderByIdAsc(Long studentId);
    List<SubjectMark> findByStudentIdAndSemester(Long studentId, Integer semester);
}
