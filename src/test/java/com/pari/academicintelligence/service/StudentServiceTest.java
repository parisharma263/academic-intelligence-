package com.pari.academicintelligence.service;

import com.pari.academicintelligence.dto.StudentCreateRequest;
import com.pari.academicintelligence.dto.StudentResponse;
import com.pari.academicintelligence.dto.StudentUpdateRequest;
import com.pari.academicintelligence.entity.Student;
import com.pari.academicintelligence.exception.DuplicateStudentException;
import com.pari.academicintelligence.exception.StudentNotFoundException;
import com.pari.academicintelligence.repository.StudentRepository;
import com.pari.academicintelligence.security.StudentAccessValidator;
import com.pari.academicintelligence.service.impl.StudentServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private StudentAccessValidator studentAccessValidator;

    @InjectMocks
    private StudentServiceImpl studentService;

    private StudentCreateRequest createRequest;
    private Student sampleStudent;

    @BeforeEach
    void setUp() {
        createRequest = StudentCreateRequest.builder()
                .studentId("STU1001")
                .name("John Doe")
                .email("john.doe@university.edu")
                .department("Computer Science")
                .semester(5)
                .currentCgpa(8.5)
                .build();

        sampleStudent = Student.builder()
                .id(1L)
                .studentId("STU1001")
                .name("John Doe")
                .email("john.doe@university.edu")
                .department("Computer Science")
                .semester(5)
                .currentCgpa(8.5)
                .build();
    }

    @Test
    void createStudent_Success() {
        when(studentRepository.findByStudentId("STU1001")).thenReturn(Optional.empty());
        when(studentRepository.save(any(Student.class))).thenReturn(sampleStudent);

        StudentResponse response = studentService.createStudent(createRequest);

        assertNotNull(response);
        assertEquals("STU1001", response.getStudentId());
        assertEquals("John Doe", response.getName());
        verify(studentRepository, times(1)).save(any(Student.class));
    }

    @Test
    void createStudent_DuplicateStudentId_ThrowsException() {
        when(studentRepository.findByStudentId("STU1001")).thenReturn(Optional.of(sampleStudent));

        assertThrows(DuplicateStudentException.class, () -> studentService.createStudent(createRequest));
        verify(studentRepository, never()).save(any(Student.class));
    }

    @Test
    void getStudentById_Success() {
        when(studentRepository.findById(1L)).thenReturn(Optional.of(sampleStudent));

        StudentResponse response = studentService.getStudentById(1L);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("STU1001", response.getStudentId());
    }

    @Test
    void getStudentById_NotFound_ThrowsException() {
        when(studentRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(StudentNotFoundException.class, () -> studentService.getStudentById(999L));
    }

    @Test
    void updateStudent_Success() {
        StudentUpdateRequest updateRequest = StudentUpdateRequest.builder()
                .name("John Updated")
                .currentCgpa(9.0)
                .build();

        when(studentRepository.findById(1L)).thenReturn(Optional.of(sampleStudent));
        when(studentRepository.save(any(Student.class))).thenReturn(sampleStudent);

        StudentResponse response = studentService.updateStudent(1L, updateRequest);

        assertNotNull(response);
        verify(studentRepository, times(1)).save(any(Student.class));
    }

    @Test
    void deleteStudent_Success() {
        when(studentRepository.existsById(1L)).thenReturn(true);
        doNothing().when(studentRepository).deleteById(1L);

        assertDoesNotThrow(() -> studentService.deleteStudent(1L));
        verify(studentRepository, times(1)).deleteById(1L);
    }
}
