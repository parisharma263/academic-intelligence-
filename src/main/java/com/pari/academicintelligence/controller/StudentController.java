package com.pari.academicintelligence.controller;

import com.pari.academicintelligence.dto.StudentCreateRequest;
import com.pari.academicintelligence.dto.StudentResponse;
import com.pari.academicintelligence.dto.StudentUpdateRequest;
import com.pari.academicintelligence.service.StudentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/students")
@RequiredArgsConstructor
public class StudentController {

    private final StudentService studentService;

    @PostMapping
    public ResponseEntity<StudentResponse> createStudent(@Valid @RequestBody StudentCreateRequest request) {
        StudentResponse response = studentService.createStudent(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/{identifier}")
    public ResponseEntity<StudentResponse> getStudentByIdentifier(@PathVariable String identifier) {
        StudentResponse response = studentService.getStudentByIdentifier(identifier);
        return ResponseEntity.ok(response);
    }

    public ResponseEntity<StudentResponse> getStudentById(Long id) {
        StudentResponse response = studentService.getStudentById(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<StudentResponse>> getAllStudents() {
        List<StudentResponse> responseList = studentService.getAllStudents();
        return ResponseEntity.ok(responseList);
    }

    @PutMapping("/{id}")
    public ResponseEntity<StudentResponse> updateStudent(
            @PathVariable Long id,
            @Valid @RequestBody StudentUpdateRequest request) {
        StudentResponse response = studentService.updateStudent(id, request);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{identifier}/counseling-note")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<StudentResponse> saveCounselingNote(
            @PathVariable String identifier,
            @RequestBody Map<String, String> payload) {
        String note = payload != null ? payload.getOrDefault("counselingNote", "") : "";
        StudentResponse response = studentService.saveCounselingNote(identifier, note);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteStudent(@PathVariable Long id) {
        studentService.deleteStudent(id);
        return ResponseEntity.noContent().build();
    }
}
