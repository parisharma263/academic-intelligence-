package com.pari.academicintelligence.service;

import com.pari.academicintelligence.dto.AttendanceRequest;
import com.pari.academicintelligence.dto.AttendanceResponse;
import com.pari.academicintelligence.entity.Attendance;
import com.pari.academicintelligence.entity.Student;
import com.pari.academicintelligence.repository.AttendanceRepository;
import com.pari.academicintelligence.security.StudentAccessValidator;
import com.pari.academicintelligence.service.impl.AttendanceServiceImpl;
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
class AttendanceServiceTest {

    @Mock
    private AttendanceRepository attendanceRepository;

    @Mock
    private StudentAccessValidator accessValidator;

    @InjectMocks
    private AttendanceServiceImpl attendanceService;

    private Student student;
    private AttendanceRequest request;
    private Attendance savedAttendance;

    @BeforeEach
    void setUp() {
        student = Student.builder()
                .id(1L)
                .studentId("STU1001")
                .name("Jane Doe")
                .build();

        request = AttendanceRequest.builder()
                .subjectCode("CS101")
                .subjectName("Data Structures")
                .semester(3)
                .attendancePercentage(92.5)
                .build();

        savedAttendance = Attendance.builder()
                .id(30L)
                .student(student)
                .subjectCode("CS101")
                .subjectName("Data Structures")
                .semester(3)
                .attendancePercentage(92.5)
                .build();
    }

    @Test
    void addAttendance_Success() {
        when(accessValidator.findStudentAndVerifyAccess("STU1001")).thenReturn(student);
        when(attendanceRepository.save(any(Attendance.class))).thenReturn(savedAttendance);

        AttendanceResponse response = attendanceService.addAttendance("STU1001", request);

        assertNotNull(response);
        assertEquals(30L, response.getId());
        assertEquals(92.5, response.getAttendancePercentage());
    }

    @Test
    void getAttendance_Success() {
        when(accessValidator.findStudentAndVerifyAccess("STU1001")).thenReturn(student);
        when(attendanceRepository.findByStudentId(1L)).thenReturn(List.of(savedAttendance));

        List<AttendanceResponse> list = attendanceService.getAttendance("STU1001");

        assertEquals(1, list.size());
        assertEquals(92.5, list.get(0).getAttendancePercentage());
    }
}
