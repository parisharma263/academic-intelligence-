package com.pari.academicintelligence.service;

import com.pari.academicintelligence.dto.BacklogRequest;
import com.pari.academicintelligence.dto.BacklogResponse;
import com.pari.academicintelligence.entity.Backlog;
import com.pari.academicintelligence.entity.Student;
import com.pari.academicintelligence.repository.BacklogRepository;
import com.pari.academicintelligence.security.StudentAccessValidator;
import com.pari.academicintelligence.service.impl.BacklogServiceImpl;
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
class BacklogServiceTest {

    @Mock
    private BacklogRepository backlogRepository;

    @Mock
    private StudentAccessValidator accessValidator;

    @InjectMocks
    private BacklogServiceImpl backlogService;

    private Student student;
    private BacklogRequest request;
    private Backlog savedBacklog;

    @BeforeEach
    void setUp() {
        student = Student.builder()
                .id(1L)
                .studentId("STU1001")
                .name("Jane Doe")
                .build();

        request = BacklogRequest.builder()
                .subjectCode("MA101")
                .subjectName("Calculus")
                .semester(1)
                .status("CLEARED")
                .build();

        savedBacklog = Backlog.builder()
                .id(40L)
                .student(student)
                .subjectCode("MA101")
                .subjectName("Calculus")
                .semester(1)
                .status("CLEARED")
                .build();
    }

    @Test
    void addBacklog_Success() {
        when(accessValidator.findStudentAndVerifyAccess("STU1001")).thenReturn(student);
        when(backlogRepository.save(any(Backlog.class))).thenReturn(savedBacklog);

        BacklogResponse response = backlogService.addBacklog("STU1001", request);

        assertNotNull(response);
        assertEquals(40L, response.getId());
        assertEquals("CLEARED", response.getStatus());
    }

    @Test
    void getBacklogs_Success() {
        when(accessValidator.findStudentAndVerifyAccess("STU1001")).thenReturn(student);
        when(backlogRepository.findByStudentId(1L)).thenReturn(List.of(savedBacklog));

        List<BacklogResponse> list = backlogService.getBacklogs("STU1001");

        assertEquals(1, list.size());
        assertEquals("MA101", list.get(0).getSubjectCode());
    }
}
