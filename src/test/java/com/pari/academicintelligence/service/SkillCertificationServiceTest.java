package com.pari.academicintelligence.service;

import com.pari.academicintelligence.dto.SkillCertificationRequest;
import com.pari.academicintelligence.dto.SkillCertificationResponse;
import com.pari.academicintelligence.entity.SkillCertification;
import com.pari.academicintelligence.entity.Student;
import com.pari.academicintelligence.repository.SkillCertificationRepository;
import com.pari.academicintelligence.security.StudentAccessValidator;
import com.pari.academicintelligence.service.impl.SkillCertificationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SkillCertificationServiceTest {

    @Mock
    private SkillCertificationRepository skillCertificationRepository;

    @Mock
    private StudentAccessValidator accessValidator;

    @InjectMocks
    private SkillCertificationServiceImpl skillCertificationService;

    private Student student;
    private SkillCertificationRequest request;
    private SkillCertification savedCert;

    @BeforeEach
    void setUp() {
        student = Student.builder()
                .id(1L)
                .studentId("STU1001")
                .name("Jane Doe")
                .build();

        request = SkillCertificationRequest.builder()
                .skillName("Java")
                .certificationName("Oracle Certified Associate")
                .certificationDate(LocalDate.of(2025, 5, 10))
                .build();

        savedCert = SkillCertification.builder()
                .id(50L)
                .student(student)
                .skillName("Java")
                .certificationName("Oracle Certified Associate")
                .certificationDate(LocalDate.of(2025, 5, 10))
                .build();
    }

    @Test
    void addSkillCertification_Success() {
        when(accessValidator.findStudentAndVerifyAccess("STU1001")).thenReturn(student);
        when(skillCertificationRepository.save(any(SkillCertification.class))).thenReturn(savedCert);

        SkillCertificationResponse response = skillCertificationService.addSkillCertification("STU1001", request);

        assertNotNull(response);
        assertEquals(50L, response.getId());
        assertEquals("Java", response.getSkillName());
    }

    @Test
    void getSkillCertifications_Success() {
        when(accessValidator.findStudentAndVerifyAccess("STU1001")).thenReturn(student);
        when(skillCertificationRepository.findByStudentId(1L)).thenReturn(List.of(savedCert));

        List<SkillCertificationResponse> list = skillCertificationService.getSkillCertifications("STU1001");

        assertEquals(1, list.size());
        assertEquals("Oracle Certified Associate", list.get(0).getCertificationName());
    }
}
