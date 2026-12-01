package com.pari.academicintelligence.repository;

import com.pari.academicintelligence.entity.SkillCertification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SkillCertificationRepository extends JpaRepository<SkillCertification, Long> {
    List<SkillCertification> findByStudentId(Long studentId);
    List<SkillCertification> findByStudentIdOrderByIdAsc(Long studentId);
}
