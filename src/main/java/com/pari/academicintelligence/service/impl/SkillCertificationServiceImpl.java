package com.pari.academicintelligence.service.impl;

import com.pari.academicintelligence.dto.SkillCertificationRequest;
import com.pari.academicintelligence.dto.SkillCertificationResponse;
import com.pari.academicintelligence.entity.SkillCertification;
import com.pari.academicintelligence.entity.Student;
import com.pari.academicintelligence.repository.SkillCertificationRepository;
import com.pari.academicintelligence.security.StudentAccessValidator;
import com.pari.academicintelligence.service.SkillCertificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SkillCertificationServiceImpl implements SkillCertificationService {

    private final SkillCertificationRepository skillCertificationRepository;
    private final StudentAccessValidator accessValidator;

    @Override
    @Transactional
    public SkillCertificationResponse addSkillCertification(String studentIdentifier, SkillCertificationRequest request) {
        Student student = accessValidator.findStudentAndVerifyAccess(studentIdentifier);

        SkillCertification certification = SkillCertification.builder()
                .student(student)
                .skillName(request.getSkillName())
                .certificationName(request.getCertificationName())
                .certificationDate(request.getCertificationDate())
                .build();

        SkillCertification saved = skillCertificationRepository.save(certification);
        return mapToResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SkillCertificationResponse> getSkillCertifications(String studentIdentifier) {
        Student student = accessValidator.findStudentAndVerifyAccess(studentIdentifier);
        List<SkillCertification> records = skillCertificationRepository.findByStudentId(student.getId());
        return records.stream()
                .sorted(Comparator.comparing(SkillCertification::getId, Comparator.nullsLast(Long::compareTo)))
                .map(this::mapToResponse)
                .toList();
    }

    private SkillCertificationResponse mapToResponse(SkillCertification cert) {
        return SkillCertificationResponse.builder()
                .id(cert.getId())
                .studentId(cert.getStudent().getStudentId())
                .skillName(cert.getSkillName())
                .certificationName(cert.getCertificationName())
                .certificationDate(cert.getCertificationDate())
                .build();
    }
}
