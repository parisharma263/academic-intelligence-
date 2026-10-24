package com.pari.academicintelligence.security;

import com.pari.academicintelligence.entity.Student;
import com.pari.academicintelligence.exception.StudentNotFoundException;
import com.pari.academicintelligence.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class StudentAccessValidator {

    private final StudentRepository studentRepository;

    @Transactional(readOnly = true)
    public Student findStudentAndVerifyAccess(String identifier) {
        Student student = findStudentByIdentifier(identifier);
        verifyAccessToStudent(student);
        return student;
    }

    public Student findStudentByIdentifier(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new StudentNotFoundException("Student identifier cannot be empty");
        }

        Optional<Student> studentOpt = studentRepository.findByStudentId(identifier);
        if (studentOpt.isPresent()) {
            return studentOpt.get();
        }

        try {
            Long id = Long.parseLong(identifier);
            return studentRepository.findById(id)
                    .orElseThrow(() -> new StudentNotFoundException("Student not found with ID: " + identifier));
        } catch (NumberFormatException e) {
            throw new StudentNotFoundException("Student not found with studentId: " + identifier);
        }
    }

    public void verifyAccessToStudent(Student targetStudent) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new AccessDeniedException("Full authentication is required");
        }

        boolean isAdminOrFaculty = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_FACULTY"));

        if (isAdminOrFaculty) {
            return;
        }

        String currentUsername = auth.getName();

        if (targetStudent.getUser() != null) {
            try {
                if (currentUsername.equalsIgnoreCase(targetStudent.getUser().getUsername())) {
                    return;
                }
            } catch (Exception ignored) {
                // Ignore lazy proxy issues if any
            }
        }
        if (currentUsername.equalsIgnoreCase(targetStudent.getStudentId()) || currentUsername.equalsIgnoreCase(targetStudent.getEmail())) {
            return;
        }

        throw new AccessDeniedException("You are not authorized to access or modify this student's data");
    }

    public void verifyFacultyOrAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new AccessDeniedException("Full authentication is required");
        }

        boolean isAdminOrFaculty = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_FACULTY"));

        if (!isAdminOrFaculty) {
            throw new AccessDeniedException("Only faculty and admin users can perform bulk CSV operations");
        }
    }
}
