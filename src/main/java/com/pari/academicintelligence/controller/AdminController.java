package com.pari.academicintelligence.controller;

import com.pari.academicintelligence.dto.AdminAccountCreateRequest;
import com.pari.academicintelligence.entity.*;
import com.pari.academicintelligence.exception.DuplicateStudentException;
import com.pari.academicintelligence.exception.UserAlreadyExistsException;
import com.pari.academicintelligence.repository.*;
import com.pari.academicintelligence.service.PredictionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@Slf4j
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final AcademicRecordRepository academicRecordRepository;
    private final AttendanceRepository attendanceRepository;
    private final SubjectMarkRepository subjectMarkRepository;
    private final PasswordEncoder passwordEncoder;
    private final PredictionService predictionService;

    @PostMapping("/accounts")
    @Transactional
    public ResponseEntity<Map<String, Object>> provisionAccount(@Valid @RequestBody AdminAccountCreateRequest request) {
        String roleStr = request.getRole().trim().toUpperCase();
        if (!roleStr.equals("STUDENT") && !roleStr.equals("FACULTY")) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Invalid role: must be either 'STUDENT' or 'FACULTY'"
            ));
        }

        if (userRepository.existsByUsername(request.getUsername())) {
            throw new UserAlreadyExistsException("User ID / Username '" + request.getUsername() + "' is already registered");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new UserAlreadyExistsException("Email '" + request.getEmail() + "' is already registered");
        }

        Role assignedRole = Role.valueOf(roleStr);
        User user = User.builder()
                .username(request.getUsername().trim())
                .email(request.getEmail().trim())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(assignedRole)
                .build();
        User savedUser = userRepository.save(user);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("status", "SUCCESS");
        response.put("userId", savedUser.getId());
        response.put("username", savedUser.getUsername());
        response.put("email", savedUser.getEmail());
        response.put("role", savedUser.getRole().name());

        if (assignedRole == Role.STUDENT) {
            if (studentRepository.findByStudentId(request.getUsername()).isPresent()) {
                throw new DuplicateStudentException("Student profile with roll number '" + request.getUsername() + "' already exists");
            }

            String department = request.getDepartment() != null && !request.getDepartment().isBlank()
                    ? request.getDepartment().trim()
                    : "Computer Science and Engineering";
            int semester = request.getSemester() != null && request.getSemester() >= 1 ? request.getSemester() : 1;
            double cgpa = request.getCurrentCgpa() != null && request.getCurrentCgpa() >= 0.0 ? request.getCurrentCgpa() : 7.5;
            double attendancePct = request.getAttendancePercentage() != null ? request.getAttendancePercentage() : 80.0;

            Student student = Student.builder()
                    .studentId(request.getUsername().trim())
                    .name(request.getName().trim())
                    .email(request.getEmail().trim())
                    .department(department)
                    .semester(semester)
                    .currentCgpa(cgpa)
                    .user(savedUser)
                    .build();
            Student savedStudent = studentRepository.save(student);

            academicRecordRepository.save(AcademicRecord.builder()
                    .student(savedStudent)
                    .semester(semester)
                    .sgpa(cgpa)
                    .totalCredits(semester * 22)
                    .earnedCredits(semester * 22)
                    .build());

            subjectMarkRepository.save(SubjectMark.builder()
                    .student(savedStudent)
                    .subjectCode("CORE" + semester + "01")
                    .subjectName("Core Foundation Module")
                    .semester(semester)
                    .marks(Math.min(100.0, Math.max(40.0, cgpa * 9.5)))
                    .grade(cgpa >= 8.5 ? "A+" : cgpa >= 7.0 ? "A" : cgpa >= 6.0 ? "B" : "C")
                    .build());

            attendanceRepository.save(Attendance.builder()
                    .student(savedStudent)
                    .subjectCode("CORE" + semester + "01")
                    .subjectName("Core Foundation Module")
                    .semester(semester)
                    .attendancePercentage(attendancePct)
                    .build());

            predictionService.ensureSystemPrediction(savedStudent.getStudentId(), true);

            response.put("name", savedStudent.getName());
            response.put("department", savedStudent.getDepartment());
            response.put("semester", savedStudent.getSemester());
            response.put("currentCgpa", savedStudent.getCurrentCgpa());
            response.put("message", "Student account and academic foundation profile successfully provisioned!");
        } else {
            response.put("name", request.getName().trim());
            response.put("message", "Faculty mentor account successfully provisioned!");
        }

        log.info("Administrator provisioned new account: username={}, role={}", request.getUsername(), roleStr);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/accounts")
    public ResponseEntity<List<Map<String, Object>>> listAllAccounts() {
        List<User> users = userRepository.findAll();
        users.sort(Comparator.comparing(User::getId, Comparator.nullsLast(Long::compareTo)));
        List<Map<String, Object>> result = new ArrayList<>();
        for (User u : users) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", u.getId());
            item.put("username", u.getUsername());
            item.put("email", u.getEmail());
            item.put("role", u.getRole().name());

            if (u.getRole() == Role.STUDENT) {
                studentRepository.findByUserId(u.getId()).ifPresent(s -> {
                    item.put("name", s.getName());
                    item.put("department", s.getDepartment());
                    item.put("currentCgpa", s.getCurrentCgpa());
                });
            }
            result.add(item);
        }
        return ResponseEntity.ok(result);
    }
}
