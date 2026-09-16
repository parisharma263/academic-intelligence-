package com.pari.academicintelligence.controller;

import com.pari.academicintelligence.dto.StudentCreateRequest;
import com.pari.academicintelligence.dto.StudentResponse;
import com.pari.academicintelligence.dto.StudentUpdateRequest;
import com.pari.academicintelligence.service.StudentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentControllerTest {

    @Mock
    private StudentService studentService;

    @InjectMocks
    private StudentController studentController;

    private StudentCreateRequest createRequest;
    private StudentResponse sampleResponse;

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

        sampleResponse = StudentResponse.builder()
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
    void createStudent_Returns201Created() {
        when(studentService.createStudent(any(StudentCreateRequest.class))).thenReturn(sampleResponse);

        ResponseEntity<StudentResponse> responseEntity = studentController.createStudent(createRequest);

        assertEquals(HttpStatus.CREATED, responseEntity.getStatusCode());
        assertNotNull(responseEntity.getBody());
        assertEquals("STU1001", responseEntity.getBody().getStudentId());
    }

    @Test
    void getStudentById_Returns200OK() {
        when(studentService.getStudentById(1L)).thenReturn(sampleResponse);

        ResponseEntity<StudentResponse> responseEntity = studentController.getStudentById(1L);

        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertNotNull(responseEntity.getBody());
        assertEquals(1L, responseEntity.getBody().getId());
    }

    @Test
    void getAllStudents_Returns200OK() {
        when(studentService.getAllStudents()).thenReturn(List.of(sampleResponse));

        ResponseEntity<List<StudentResponse>> responseEntity = studentController.getAllStudents();

        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertNotNull(responseEntity.getBody());
        assertEquals(1, responseEntity.getBody().size());
    }

    @Test
    void updateStudent_Returns200OK() {
        StudentUpdateRequest updateRequest = StudentUpdateRequest.builder().name("Updated Name").build();
        when(studentService.updateStudent(eq(1L), any(StudentUpdateRequest.class))).thenReturn(sampleResponse);

        ResponseEntity<StudentResponse> responseEntity = studentController.updateStudent(1L, updateRequest);

        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertNotNull(responseEntity.getBody());
    }

    @Test
    void deleteStudent_Returns204NoContent() {
        doNothing().when(studentService).deleteStudent(1L);

        ResponseEntity<Void> responseEntity = studentController.deleteStudent(1L);

        assertEquals(HttpStatus.NO_CONTENT, responseEntity.getStatusCode());
        verify(studentService, times(1)).deleteStudent(1L);
    }
}
