package com.pari.academicintelligence.service;

import com.pari.academicintelligence.dto.AcademicRecordRequest;
import com.pari.academicintelligence.dto.AcademicRecordResponse;
import com.pari.academicintelligence.dto.CsvUploadResponse;
import com.pari.academicintelligence.entity.AcademicRecord;
import com.pari.academicintelligence.entity.Student;
import com.pari.academicintelligence.exception.CsvValidationException;
import com.pari.academicintelligence.exception.InvalidCsvException;
import com.pari.academicintelligence.exception.StudentNotFoundException;
import com.pari.academicintelligence.repository.AcademicRecordRepository;
import com.pari.academicintelligence.repository.StudentRepository;
import com.pari.academicintelligence.security.StudentAccessValidator;
import com.pari.academicintelligence.service.impl.AcademicRecordServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AcademicRecordServiceTest {

    @Mock
    private AcademicRecordRepository academicRecordRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private StudentAccessValidator accessValidator;

    @InjectMocks
    private AcademicRecordServiceImpl academicRecordService;

    private Student student;
    private AcademicRecordRequest validRequest;
    private AcademicRecord savedRecord;

    @BeforeEach
    void setUp() {
        student = Student.builder()
                .id(1L)
                .studentId("STU1001")
                .name("John Doe")
                .email("john@example.com")
                .department("CS")
                .semester(5)
                .currentCgpa(8.5)
                .build();

        validRequest = AcademicRecordRequest.builder()
                .semester(5)
                .sgpa(8.8)
                .totalCredits(24)
                .earnedCredits(24)
                .build();

        savedRecord = AcademicRecord.builder()
                .id(10L)
                .student(student)
                .semester(5)
                .sgpa(8.8)
                .totalCredits(24)
                .earnedCredits(24)
                .build();
    }

    @Test
    void addAcademicRecord_Success() {
        when(accessValidator.findStudentAndVerifyAccess("STU1001")).thenReturn(student);
        when(academicRecordRepository.save(any(AcademicRecord.class))).thenReturn(savedRecord);

        AcademicRecordResponse response = academicRecordService.addAcademicRecord("STU1001", validRequest);

        assertNotNull(response);
        assertEquals(10L, response.getId());
        assertEquals("STU1001", response.getStudentId());
        assertEquals(8.8, response.getSgpa());
        verify(academicRecordRepository, times(1)).save(any(AcademicRecord.class));
    }

    @Test
    void addAcademicRecord_StudentNotFound_ThrowsException() {
        when(accessValidator.findStudentAndVerifyAccess("STU9999"))
                .thenThrow(new StudentNotFoundException("Student not found"));

        assertThrows(StudentNotFoundException.class, () ->
                academicRecordService.addAcademicRecord("STU9999", validRequest));
    }

    @Test
    void getAcademicRecords_Success() {
        when(accessValidator.findStudentAndVerifyAccess("STU1001")).thenReturn(student);
        when(academicRecordRepository.findByStudentIdOrderBySemesterAsc(1L)).thenReturn(List.of(savedRecord));

        List<AcademicRecordResponse> records = academicRecordService.getAcademicRecords("STU1001");

        assertEquals(1, records.size());
        assertEquals(8.8, records.get(0).getSgpa());
    }

    @Test
    void processCsvUpload_Success() {
        String csvContent = "studentId,semester,sgpa,totalCredits,earnedCredits\nSTU1001,5,8.8,24,24\n";
        MockMultipartFile file = new MockMultipartFile(
                "file", "academics.csv", "text/csv", csvContent.getBytes(StandardCharsets.UTF_8));

        when(studentRepository.findByStudentId("STU1001")).thenReturn(Optional.of(student));
        when(academicRecordRepository.save(any(AcademicRecord.class))).thenReturn(savedRecord);

        CsvUploadResponse response = academicRecordService.processCsvUpload(file);

        assertEquals(1, response.getTotalRows());
        assertEquals(1, response.getSuccessfulRows());
        assertEquals(0, response.getFailedRows());
        assertTrue(response.getErrors().isEmpty());
    }

    @Test
    void processCsvUpload_EmptyFile_ThrowsInvalidCsvException() {
        MockMultipartFile emptyFile = new MockMultipartFile(
                "file", "empty.csv", "text/csv", new byte[0]);

        assertThrows(InvalidCsvException.class, () -> academicRecordService.processCsvUpload(emptyFile));
    }

    @Test
    void processCsvUpload_NonCsvFile_ThrowsInvalidCsvException() {
        MockMultipartFile textFile = new MockMultipartFile(
                "file", "data.txt", "text/plain", "some text".getBytes(StandardCharsets.UTF_8));

        assertThrows(InvalidCsvException.class, () -> academicRecordService.processCsvUpload(textFile));
    }

    @Test
    void processCsvUpload_MissingHeaders_ThrowsCsvValidationException() {
        String invalidHeaderCsv = "studentId,semester,sgpa\nSTU1001,5,8.8\n";
        MockMultipartFile file = new MockMultipartFile(
                "file", "bad_header.csv", "text/csv", invalidHeaderCsv.getBytes(StandardCharsets.UTF_8));

        assertThrows(CsvValidationException.class, () -> academicRecordService.processCsvUpload(file));
    }

    @Test
    void processCsvUpload_WithRowErrors_ReturnsCsvUploadResponseWithErrors() {
        String csvContent = "studentId,semester,sgpa,totalCredits,earnedCredits\n" +
                "STU1001,5,8.8,24,24\n" +
                "STU9999,5,7.0,20,20\n" +
                "STU1001,15,8.0,20,20\n";
        MockMultipartFile file = new MockMultipartFile(
                "file", "mixed.csv", "text/csv", csvContent.getBytes(StandardCharsets.UTF_8));

        when(studentRepository.findByStudentId("STU1001")).thenReturn(Optional.of(student));
        when(studentRepository.findByStudentId("STU9999")).thenReturn(Optional.empty());

        CsvUploadResponse response = academicRecordService.processCsvUpload(file);

        assertEquals(3, response.getTotalRows());
        assertEquals(1, response.getSuccessfulRows());
        assertEquals(2, response.getFailedRows());
        assertEquals(2, response.getErrors().size());
    }
}
