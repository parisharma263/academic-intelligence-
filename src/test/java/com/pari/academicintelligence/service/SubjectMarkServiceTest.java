package com.pari.academicintelligence.service;

import com.pari.academicintelligence.dto.SubjectMarkRequest;
import com.pari.academicintelligence.dto.SubjectMarkResponse;
import com.pari.academicintelligence.entity.Student;
import com.pari.academicintelligence.entity.SubjectMark;
import com.pari.academicintelligence.repository.SubjectMarkRepository;
import com.pari.academicintelligence.security.StudentAccessValidator;
import com.pari.academicintelligence.service.impl.SubjectMarkServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SubjectMarkServiceTest {

    @Mock
    private SubjectMarkRepository subjectMarkRepository;

    @Mock
    private StudentAccessValidator accessValidator;

    @InjectMocks
    private SubjectMarkServiceImpl subjectMarkService;

    private Student student;
    private SubjectMarkRequest request;
    private SubjectMark savedMark;

    @BeforeEach
    void setUp() {
        student = Student.builder()
                .id(1L)
                .studentId("STU1001")
                .name("Jane Doe")
                .build();

        request = SubjectMarkRequest.builder()
                .subjectCode("CS101")
                .subjectName("Data Structures")
                .semester(3)
                .marks(85.0)
                .grade("A")
                .build();

        savedMark = SubjectMark.builder()
                .id(20L)
                .student(student)
                .subjectCode("CS101")
                .subjectName("Data Structures")
                .semester(3)
                .marks(85.0)
                .grade("A")
                .build();
    }

    @Test
    void addSubjectMark_Success() {
        when(accessValidator.findStudentAndVerifyAccess("STU1001")).thenReturn(student);
        when(subjectMarkRepository.save(any(SubjectMark.class))).thenReturn(savedMark);

        SubjectMarkResponse response = subjectMarkService.addSubjectMark("STU1001", request);

        assertNotNull(response);
        assertEquals(20L, response.getId());
        assertEquals("CS101", response.getSubjectCode());
        assertEquals("A", response.getGrade());
    }

    @Test
    void getSubjectMarks_Success() {
        when(accessValidator.findStudentAndVerifyAccess("STU1001")).thenReturn(student);
        when(subjectMarkRepository.findByStudentId(1L)).thenReturn(List.of(savedMark));

        List<SubjectMarkResponse> list = subjectMarkService.getSubjectMarks("STU1001");

        assertEquals(1, list.size());
        assertEquals("CS101", list.get(0).getSubjectCode());
    }
}
