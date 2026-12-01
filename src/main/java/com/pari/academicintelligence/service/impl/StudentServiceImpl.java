package com.pari.academicintelligence.service.impl;

import com.pari.academicintelligence.dto.StudentCreateRequest;
import com.pari.academicintelligence.dto.StudentResponse;
import com.pari.academicintelligence.dto.StudentUpdateRequest;
import com.pari.academicintelligence.entity.Student;
import com.pari.academicintelligence.exception.DuplicateStudentException;
import com.pari.academicintelligence.exception.StudentNotFoundException;
import com.pari.academicintelligence.repository.StudentRepository;
import com.pari.academicintelligence.security.StudentAccessValidator;
import com.pari.academicintelligence.service.StudentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class StudentServiceImpl implements StudentService {

    private final StudentRepository studentRepository;
    private final StudentAccessValidator studentAccessValidator;

    @Override
    public StudentResponse createStudent(StudentCreateRequest request) {
        if (studentRepository.findByStudentId(request.getStudentId()).isPresent()) {
            throw new DuplicateStudentException("Student with ID '" + request.getStudentId() + "' already exists.");
        }

        Student student = Student.builder()
                .studentId(request.getStudentId())
                .name(request.getName())
                .email(request.getEmail())
                .department(request.getDepartment())
                .semester(request.getSemester())
                .currentCgpa(request.getCurrentCgpa())
                .build();

        Student savedStudent = studentRepository.save(student);
        return mapToResponse(savedStudent);
    }

    @Override
    @Transactional(readOnly = true)
    public StudentResponse getStudentById(Long id) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new StudentNotFoundException("Student not found with ID: " + id));
        return mapToResponse(student);
    }

    @Override
    @Transactional(readOnly = true)
    public StudentResponse getStudentByIdentifier(String identifier) {
        if (studentAccessValidator != null) {
            Student student = studentAccessValidator.findStudentAndVerifyAccess(identifier);
            return mapToResponse(student);
        }
        Student student = studentRepository.findByStudentId(identifier)
                .or(() -> {
                    try {
                        return studentRepository.findById(Long.parseLong(identifier));
                    } catch (NumberFormatException e) {
                        return Optional.empty();
                    }
                })
                .orElseThrow(() -> new StudentNotFoundException("Student not found with identifier: " + identifier));
        return mapToResponse(student);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentResponse> getAllStudents() {
        return studentRepository.findAll()
                .stream()
                .sorted(Comparator.comparing(Student::getId, Comparator.nullsLast(Long::compareTo)))
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public StudentResponse updateStudent(Long id, StudentUpdateRequest request) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new StudentNotFoundException("Student not found with ID: " + id));

        if (request.getName() != null && !request.getName().isBlank()) {
            student.setName(request.getName());
        }
        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            student.setEmail(request.getEmail());
        }
        if (request.getDepartment() != null && !request.getDepartment().isBlank()) {
            student.setDepartment(request.getDepartment());
        }
        if (request.getSemester() != null) {
            student.setSemester(request.getSemester());
        }
        if (request.getCurrentCgpa() != null) {
            student.setCurrentCgpa(request.getCurrentCgpa());
        }

        Student updatedStudent = studentRepository.save(student);
        return mapToResponse(updatedStudent);
    }

    @Override
    public StudentResponse saveCounselingNote(String identifier, String counselingNote) {
        if (studentAccessValidator != null) {
            studentAccessValidator.verifyFacultyOrAdmin();
        }
        Student student = studentAccessValidator != null
                ? studentAccessValidator.findStudentByIdentifier(identifier)
                : studentRepository.findByStudentId(identifier)
                        .orElseThrow(() -> new StudentNotFoundException("Student not found with identifier: " + identifier));

        student.setCounselingNote(counselingNote != null ? counselingNote.trim() : "");
        student.setCounselingUpdatedAt(LocalDateTime.now());
        Student saved = studentRepository.save(student);
        return mapToResponse(saved);
    }

    @Override
    public void deleteStudent(Long id) {
        if (!studentRepository.existsById(id)) {
            throw new StudentNotFoundException("Student not found with ID: " + id);
        }
        studentRepository.deleteById(id);
    }

    private StudentResponse mapToResponse(Student student) {
        return StudentResponse.builder()
                .id(student.getId())
                .studentId(student.getStudentId())
                .name(student.getName())
                .email(student.getEmail())
                .department(student.getDepartment())
                .semester(student.getSemester())
                .currentCgpa(student.getCurrentCgpa())
                .counselingNote(student.getCounselingNote())
                .counselingUpdatedAt(student.getCounselingUpdatedAt())
                .build();
    }
}
