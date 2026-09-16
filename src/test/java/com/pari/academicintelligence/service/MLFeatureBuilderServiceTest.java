package com.pari.academicintelligence.service;

import com.pari.academicintelligence.dto.MLPredictionRequest;
import com.pari.academicintelligence.entity.AcademicRecord;
import com.pari.academicintelligence.entity.Attendance;
import com.pari.academicintelligence.entity.Backlog;
import com.pari.academicintelligence.entity.Student;
import com.pari.academicintelligence.entity.SubjectMark;
import com.pari.academicintelligence.exception.InsufficientAcademicDataException;
import com.pari.academicintelligence.exception.StudentNotFoundException;
import com.pari.academicintelligence.repository.AcademicRecordRepository;
import com.pari.academicintelligence.repository.AttendanceRepository;
import com.pari.academicintelligence.repository.BacklogRepository;
import com.pari.academicintelligence.repository.SubjectMarkRepository;
import com.pari.academicintelligence.security.StudentAccessValidator;
import com.pari.academicintelligence.service.impl.MLFeatureBuilderServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MLFeatureBuilderServiceTest {

    @Mock
    private StudentAccessValidator studentAccessValidator;

    @Mock
    private AcademicRecordRepository academicRecordRepository;

    @Mock
    private AttendanceRepository attendanceRepository;

    @Mock
    private BacklogRepository backlogRepository;

    @Mock
    private SubjectMarkRepository subjectMarkRepository;

    @InjectMocks
    private MLFeatureBuilderServiceImpl mlFeatureBuilderService;

    private Student student;

    @BeforeEach
    void setUp() {
        student = Student.builder()
                .id(1L)
                .studentId("STU1001")
                .name("Alice")
                .email("alice@university.edu")
                .department("CS")
                .semester(5)
                .currentCgpa(8.5)
                .build();
    }

    @Test
    void buildFeatures_Success_ReturnsCompleteRequest() {
        stubSuccessfulAcademicData();

        MLPredictionRequest request = mlFeatureBuilderService.buildFeatures("STU1001");

        assertEquals("STU1001", request.getStudentId());
        assertEquals(8.5, request.getCurrentCgpa());
        assertEquals(5, request.getSemester());
        assertEquals(85.0, request.getAttendancePercentage());
        assertEquals(2, request.getBacklogCount());
        assertEquals(24, request.getTotalCredits());
        assertEquals(22, request.getEarnedCredits());
        assertEquals(80.0, request.getAverageSubjectMarks());
        verify(studentAccessValidator).findStudentByIdentifier("STU1001");
        verify(studentAccessValidator, never()).findStudentAndVerifyAccess(anyString());
    }

    @Test
    void buildFeatures_AttendanceAverage_UsesAllPercentages() {
        when(studentAccessValidator.findStudentByIdentifier("STU1001")).thenReturn(student);
        when(attendanceRepository.findByStudentId(1L)).thenReturn(List.of(
                Attendance.builder().attendancePercentage(90.0).build(),
                Attendance.builder().attendancePercentage(70.0).build(),
                Attendance.builder().attendancePercentage(80.0).build()
        ));
        when(backlogRepository.findByStudentId(1L)).thenReturn(Collections.emptyList());
        when(academicRecordRepository.findByStudentId(1L)).thenReturn(List.of(
                AcademicRecord.builder().id(1L).semester(5).totalCredits(24).earnedCredits(24).build()
        ));
        when(subjectMarkRepository.findByStudentId(1L)).thenReturn(List.of(
                SubjectMark.builder().marks(75.0).build()
        ));

        MLPredictionRequest request = mlFeatureBuilderService.buildFeatures("STU1001");

        assertEquals(80.0, request.getAttendancePercentage());
    }

    @Test
    void buildFeatures_BacklogCount_CountsAllBacklogRecords() {
        when(studentAccessValidator.findStudentByIdentifier("STU1001")).thenReturn(student);
        when(attendanceRepository.findByStudentId(1L)).thenReturn(List.of(
                Attendance.builder().attendancePercentage(90.0).build()
        ));
        when(backlogRepository.findByStudentId(1L)).thenReturn(List.of(
                Backlog.builder().subjectCode("CS101").status("PENDING").build(),
                Backlog.builder().subjectCode("CS102").status("CLEARED").build(),
                Backlog.builder().subjectCode("CS103").status("PENDING").build()
        ));
        when(academicRecordRepository.findByStudentId(1L)).thenReturn(List.of(
                AcademicRecord.builder().id(1L).semester(5).totalCredits(20).earnedCredits(18).build()
        ));
        when(subjectMarkRepository.findByStudentId(1L)).thenReturn(List.of(
                SubjectMark.builder().marks(70.0).build()
        ));

        MLPredictionRequest request = mlFeatureBuilderService.buildFeatures("STU1001");

        assertEquals(3, request.getBacklogCount());
    }

    @Test
    void buildFeatures_AverageSubjectMarks_UsesAllMarks() {
        when(studentAccessValidator.findStudentByIdentifier("STU1001")).thenReturn(student);
        when(attendanceRepository.findByStudentId(1L)).thenReturn(List.of(
                Attendance.builder().attendancePercentage(90.0).build()
        ));
        when(backlogRepository.findByStudentId(1L)).thenReturn(Collections.emptyList());
        when(academicRecordRepository.findByStudentId(1L)).thenReturn(List.of(
                AcademicRecord.builder().id(1L).semester(5).totalCredits(24).earnedCredits(24).build()
        ));
        when(subjectMarkRepository.findByStudentId(1L)).thenReturn(List.of(
                SubjectMark.builder().marks(60.0).build(),
                SubjectMark.builder().marks(80.0).build(),
                SubjectMark.builder().marks(100.0).build()
        ));

        MLPredictionRequest request = mlFeatureBuilderService.buildFeatures("STU1001");

        assertEquals(80.0, request.getAverageSubjectMarks());
        assertEquals(0, request.getBacklogCount());
    }

    @Test
    void buildFeatures_SelectsLatestAcademicRecordByHighestSemester() {
        when(studentAccessValidator.findStudentByIdentifier("STU1001")).thenReturn(student);
        when(attendanceRepository.findByStudentId(1L)).thenReturn(List.of(
                Attendance.builder().attendancePercentage(90.0).build()
        ));
        when(backlogRepository.findByStudentId(1L)).thenReturn(Collections.emptyList());
        when(academicRecordRepository.findByStudentId(1L)).thenReturn(List.of(
                AcademicRecord.builder().id(1L).semester(3).totalCredits(18).earnedCredits(16).build(),
                AcademicRecord.builder().id(2L).semester(5).totalCredits(24).earnedCredits(22).build(),
                AcademicRecord.builder().id(3L).semester(4).totalCredits(20).earnedCredits(20).build()
        ));
        when(subjectMarkRepository.findByStudentId(1L)).thenReturn(List.of(
                SubjectMark.builder().marks(85.0).build()
        ));

        MLPredictionRequest request = mlFeatureBuilderService.buildFeatures("STU1001");

        assertEquals(24, request.getTotalCredits());
        assertEquals(22, request.getEarnedCredits());
    }

    @Test
    void buildFeatures_StudentNotFound_PropagatesException() {
        when(studentAccessValidator.findStudentByIdentifier("MISSING"))
                .thenThrow(new StudentNotFoundException("Student not found with studentId: MISSING"));

        assertThrows(StudentNotFoundException.class,
                () -> mlFeatureBuilderService.buildFeatures("MISSING"));

        verifyNoInteractions(attendanceRepository, backlogRepository, academicRecordRepository, subjectMarkRepository);
    }

    @Test
    void buildFeatures_MissingCgpaOrSemester_ThrowsInsufficientAcademicData() {
        student.setCurrentCgpa(null);
        when(studentAccessValidator.findStudentByIdentifier("STU1001")).thenReturn(student);

        InsufficientAcademicDataException ex = assertThrows(
                InsufficientAcademicDataException.class,
                () -> mlFeatureBuilderService.buildFeatures("STU1001"));

        assertTrue(ex.getMessage().toLowerCase().contains("cgpa")
                || ex.getMessage().toLowerCase().contains("semester"));
        verifyNoInteractions(attendanceRepository, backlogRepository, academicRecordRepository, subjectMarkRepository);
    }

    @Test
    void buildFeatures_NoAttendanceData_ThrowsInsufficientAcademicData() {
        when(studentAccessValidator.findStudentByIdentifier("STU1001")).thenReturn(student);
        when(attendanceRepository.findByStudentId(1L)).thenReturn(Collections.emptyList());

        assertThrows(InsufficientAcademicDataException.class,
                () -> mlFeatureBuilderService.buildFeatures("STU1001"));
    }

    @Test
    void buildFeatures_NoAcademicRecords_ThrowsInsufficientAcademicData() {
        when(studentAccessValidator.findStudentByIdentifier("STU1001")).thenReturn(student);
        when(attendanceRepository.findByStudentId(1L)).thenReturn(List.of(
                Attendance.builder().attendancePercentage(90.0).build()
        ));
        when(backlogRepository.findByStudentId(1L)).thenReturn(Collections.emptyList());
        when(academicRecordRepository.findByStudentId(1L)).thenReturn(Collections.emptyList());

        assertThrows(InsufficientAcademicDataException.class,
                () -> mlFeatureBuilderService.buildFeatures("STU1001"));
    }

    @Test
    void buildFeatures_NoSubjectMarks_ThrowsInsufficientAcademicData() {
        when(studentAccessValidator.findStudentByIdentifier("STU1001")).thenReturn(student);
        when(attendanceRepository.findByStudentId(1L)).thenReturn(List.of(
                Attendance.builder().attendancePercentage(90.0).build()
        ));
        when(backlogRepository.findByStudentId(1L)).thenReturn(Collections.emptyList());
        when(academicRecordRepository.findByStudentId(1L)).thenReturn(List.of(
                AcademicRecord.builder().id(1L).semester(5).totalCredits(24).earnedCredits(24).build()
        ));
        when(subjectMarkRepository.findByStudentId(1L)).thenReturn(Collections.emptyList());

        assertThrows(InsufficientAcademicDataException.class,
                () -> mlFeatureBuilderService.buildFeatures("STU1001"));
    }

    private void stubSuccessfulAcademicData() {
        when(studentAccessValidator.findStudentByIdentifier("STU1001")).thenReturn(student);
        when(attendanceRepository.findByStudentId(1L)).thenReturn(List.of(
                Attendance.builder().attendancePercentage(90.0).build(),
                Attendance.builder().attendancePercentage(80.0).build()
        ));
        when(backlogRepository.findByStudentId(1L)).thenReturn(List.of(
                Backlog.builder().subjectCode("CS201").status("PENDING").build(),
                Backlog.builder().subjectCode("CS202").status("PENDING").build()
        ));
        when(academicRecordRepository.findByStudentId(1L)).thenReturn(List.of(
                AcademicRecord.builder().id(1L).semester(4).totalCredits(20).earnedCredits(20).build(),
                AcademicRecord.builder().id(2L).semester(5).totalCredits(24).earnedCredits(22).build()
        ));
        when(subjectMarkRepository.findByStudentId(1L)).thenReturn(List.of(
                SubjectMark.builder().marks(70.0).build(),
                SubjectMark.builder().marks(90.0).build()
        ));
    }
}
