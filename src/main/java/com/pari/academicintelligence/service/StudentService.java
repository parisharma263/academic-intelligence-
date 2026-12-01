package com.pari.academicintelligence.service;

import com.pari.academicintelligence.dto.StudentCreateRequest;
import com.pari.academicintelligence.dto.StudentResponse;
import com.pari.academicintelligence.dto.StudentUpdateRequest;

import java.util.List;

public interface StudentService {
    StudentResponse createStudent(StudentCreateRequest request);
    StudentResponse getStudentById(Long id);
    StudentResponse getStudentByIdentifier(String identifier);
    List<StudentResponse> getAllStudents();
    StudentResponse updateStudent(Long id, StudentUpdateRequest request);
    StudentResponse saveCounselingNote(String identifier, String counselingNote);
    void deleteStudent(Long id);
}
