package com.pari.academicintelligence.service.impl;

import com.pari.academicintelligence.dto.CsvRowError;
import com.pari.academicintelligence.dto.CsvUploadResponse;
import com.pari.academicintelligence.dto.IngestionCommitRequest;
import com.pari.academicintelligence.dto.IngestionPreviewResponse;
import com.pari.academicintelligence.entity.*;
import com.pari.academicintelligence.exception.InvalidCsvException;
import com.pari.academicintelligence.repository.*;
import com.pari.academicintelligence.security.StudentAccessValidator;
import com.pari.academicintelligence.service.IngestionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class IngestionServiceImpl implements IngestionService {

    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final AcademicRecordRepository academicRecordRepository;
    private final AttendanceRepository attendanceRepository;
    private final BacklogRepository backlogRepository;
    private final PredictionHistoryRepository predictionHistoryRepository;
    private final StudentAccessValidator accessValidator;
    private final PasswordEncoder passwordEncoder;

    @Override
    public String getCsvTemplate() {
        return "student_id,name,email,department,semester,cgpa,attendance_percentage,backlogs,total_credits,earned_credits\n" +
                "2310992301,Karan Gupta,karan.gupta@chitkara.edu.in,Computer Science and Engineering,5,8.15,86.0,0,110,110\n" +
                "2310992302,Riya Sen,riya.sen@chitkara.edu.in,Computer Science and Engineering,5,6.40,68.5,2,110,102\n";
    }

    @Override
    @Transactional(readOnly = true)
    public IngestionPreviewResponse previewCsv(MultipartFile file) {
        accessValidator.verifyFacultyOrAdmin();

        if (file == null || file.isEmpty()) {
            throw new InvalidCsvException("Uploaded CSV file is empty");
        }

        List<IngestionPreviewResponse.PreviewRow> rows = new ArrayList<>();
        List<CsvRowError> errors = new ArrayList<>();
        int validCount = 0;
        int invalidCount = 0;

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String headerLine = reader.readLine();
            if (headerLine == null || headerLine.isBlank()) {
                throw new InvalidCsvException("CSV file contains no headers or rows");
            }

            List<String> headers = Arrays.stream(headerLine.split(","))
                    .map(h -> h.trim().toLowerCase().replace("_", "").replace(" ", ""))
                    .toList();

            int idIdx = headers.indexOf("studentid");
            int nameIdx = headers.indexOf("name");
            int emailIdx = headers.indexOf("email");
            int deptIdx = headers.indexOf("department");
            int semIdx = headers.indexOf("semester");
            int cgpaIdx = headers.indexOf("cgpa");
            int attIdx = headers.indexOf("attendancepercentage");
            if (attIdx == -1) attIdx = headers.indexOf("attendance");
            int blIdx = headers.indexOf("backlogs");
            int totalCredIdx = headers.indexOf("totalcredits");
            int earnedCredIdx = headers.indexOf("earnedcredits");

            if (idIdx == -1 || semIdx == -1 || cgpaIdx == -1) {
                throw new InvalidCsvException("Required CSV headers missing: student_id, semester, cgpa");
            }

            String line;
            int rowNum = 1;
            while ((line = reader.readLine()) != null) {
                rowNum++;
                if (line.isBlank()) continue;

                String[] cols = line.split(",", -1);
                String studentId = cols.length > idIdx ? cols[idIdx].trim() : "";
                String name = (nameIdx != -1 && cols.length > nameIdx) ? cols[nameIdx].trim() : "Student " + studentId;
                String email = (emailIdx != -1 && cols.length > emailIdx) ? cols[emailIdx].trim() : studentId + "@chitkara.edu.in";
                String dept = (deptIdx != -1 && cols.length > deptIdx && !cols[deptIdx].isBlank()) ? cols[deptIdx].trim() : "Computer Science and Engineering";

                String semStr = cols.length > semIdx ? cols[semIdx].trim() : "";
                String cgpaStr = cols.length > cgpaIdx ? cols[cgpaIdx].trim() : "";
                String attStr = (attIdx != -1 && cols.length > attIdx) ? cols[attIdx].trim() : "75.0";
                String blStr = (blIdx != -1 && cols.length > blIdx) ? cols[blIdx].trim() : "0";
                String totalCredStr = (totalCredIdx != -1 && cols.length > totalCredIdx) ? cols[totalCredIdx].trim() : "110";
                String earnedCredStr = (earnedCredIdx != -1 && cols.length > earnedCredIdx) ? cols[earnedCredIdx].trim() : "110";

                boolean valid = true;
                StringBuilder errorMsg = new StringBuilder();

                if (studentId.isBlank()) {
                    valid = false;
                    errorMsg.append("Student ID is missing. ");
                }

                int sem = 1;
                try {
                    sem = Integer.parseInt(semStr);
                    if (sem < 1 || sem > 12) {
                        valid = false;
                        errorMsg.append("Semester must be between 1 and 12. ");
                    }
                } catch (Exception e) {
                    valid = false;
                    errorMsg.append("Invalid semester format. ");
                }

                double cgpa = 0.0;
                try {
                    cgpa = Double.parseDouble(cgpaStr);
                    if (cgpa < 0.0 || cgpa > 10.0) {
                        valid = false;
                        errorMsg.append("CGPA must be between 0.0 and 10.0. ");
                    }
                } catch (Exception e) {
                    valid = false;
                    errorMsg.append("Invalid CGPA numeric format. ");
                }

                double att = 75.0;
                try {
                    att = Double.parseDouble(attStr);
                    if (att < 0.0 || att > 100.0) {
                        valid = false;
                        errorMsg.append("Attendance must be between 0.0 and 100.0. ");
                    }
                } catch (Exception e) {
                    valid = false;
                    errorMsg.append("Invalid attendance format. ");
                }

                int backlogs = 0;
                try {
                    backlogs = Integer.parseInt(blStr);
                    if (backlogs < 0) {
                        valid = false;
                        errorMsg.append("Backlogs cannot be negative. ");
                    }
                } catch (Exception e) {
                    valid = false;
                    errorMsg.append("Invalid backlog format. ");
                }

                int totalCred = 110;
                int earnedCred = 110;
                try {
                    totalCred = Integer.parseInt(totalCredStr);
                    earnedCred = Integer.parseInt(earnedCredStr);
                } catch (Exception ignored) {
                }

                if (valid) {
                    validCount++;
                } else {
                    invalidCount++;
                    errors.add(new CsvRowError(rowNum, studentId, errorMsg.toString().trim()));
                }

                rows.add(IngestionPreviewResponse.PreviewRow.builder()
                        .rowNumber(rowNum)
                        .studentId(studentId)
                        .name(name)
                        .email(email)
                        .department(dept)
                        .semester(sem)
                        .cgpa(cgpa)
                        .attendance(att)
                        .backlogs(backlogs)
                        .totalCredits(totalCred)
                        .earnedCredits(earnedCred)
                        .valid(valid)
                        .errorMessage(valid ? "Valid record" : errorMsg.toString().trim())
                        .build());
            }
        } catch (InvalidCsvException ex) {
            throw ex;
        } catch (Exception e) {
            log.error("Failed to parse CSV preview", e);
            throw new InvalidCsvException("Error parsing CSV: " + e.getMessage());
        }

        return IngestionPreviewResponse.builder()
                .totalRows(rows.size())
                .validRowCount(validCount)
                .invalidRowCount(invalidCount)
                .rows(rows)
                .errors(errors)
                .build();
    }

    @Override
    @Transactional
    public CsvUploadResponse commitBatch(IngestionCommitRequest request) {
        accessValidator.verifyFacultyOrAdmin();

        if (request == null || request.getRowsToCommit() == null || request.getRowsToCommit().isEmpty()) {
            throw new InvalidCsvException("No records provided to commit");
        }

        int success = 0;
        int failed = 0;
        List<CsvRowError> errors = new ArrayList<>();

        for (IngestionPreviewResponse.PreviewRow row : request.getRowsToCommit()) {
            if (!row.isValid()) {
                failed++;
                errors.add(new CsvRowError(row.getRowNumber(), row.getStudentId(), row.getErrorMessage()));
                continue;
            }

            try {
                // 1. Find or create User
                User user = userRepository.findByUsername(row.getStudentId())
                        .orElseGet(() -> userRepository.save(User.builder()
                                .username(row.getStudentId())
                                .email(row.getEmail())
                                .password(passwordEncoder.encode("student123"))
                                .role(Role.STUDENT)
                                .build()));

                // 2. Find or create Student
                Student student = studentRepository.findByStudentId(row.getStudentId())
                        .orElseGet(() -> Student.builder()
                                .studentId(row.getStudentId())
                                .build());

                student.setName(row.getName());
                student.setEmail(row.getEmail());
                student.setDepartment(row.getDepartment());
                student.setSemester(row.getSemester());
                student.setCurrentCgpa(row.getCgpa());
                student.setUser(user);
                Student savedStudent = studentRepository.save(student);

                // 3. Create Academic Record
                AcademicRecord record = AcademicRecord.builder()
                        .student(savedStudent)
                        .semester(row.getSemester())
                        .sgpa(row.getCgpa())
                        .totalCredits(row.getTotalCredits())
                        .earnedCredits(row.getEarnedCredits())
                        .build();
                academicRecordRepository.save(record);

                // 4. Create Attendance
                attendanceRepository.save(Attendance.builder()
                        .student(savedStudent)
                        .subjectCode("SEM" + row.getSemester() + "-CORE")
                        .subjectName("Core Semester Course")
                        .semester(row.getSemester())
                        .attendancePercentage(row.getAttendance())
                        .build());

                // 5. Backlogs if specified
                if (row.getBacklogs() != null && row.getBacklogs() > 0) {
                    for (int i = 1; i <= row.getBacklogs(); i++) {
                        backlogRepository.save(Backlog.builder()
                                .student(savedStudent)
                                .subjectCode("BACKLOG-" + i)
                                .subjectName("Incomplete Course Module " + i)
                                .semester(row.getSemester())
                                .status("Active")
                                .build());
                    }
                }

                // 6. Generate initial prediction record
                double risk = 0.10;
                double placement = 0.85;
                String riskLevel = "LOW";
                if (row.getCgpa() < 6.5 || row.getAttendance() < 70.0 || (row.getBacklogs() != null && row.getBacklogs() >= 2)) {
                    risk = 0.76;
                    placement = 0.32;
                    riskLevel = "HIGH";
                } else if (row.getCgpa() < 7.5 || row.getAttendance() < 75.0 || (row.getBacklogs() != null && row.getBacklogs() >= 1)) {
                    risk = 0.44;
                    placement = 0.62;
                    riskLevel = "MODERATE";
                }

                predictionHistoryRepository.save(PredictionHistory.builder()
                        .student(savedStudent)
                        .dropoutRisk(risk)
                        .placementProbability(placement)
                        .riskLevel(riskLevel)
                        .recommendation("Batch ingested record. Automated initial diagnostic score computed.")
                        .createdAt(LocalDateTime.now())
                        .build());

                success++;
            } catch (Exception e) {
                log.error("Failed to commit row {}: {}", row.getRowNumber(), e.getMessage());
                failed++;
                errors.add(new CsvRowError(row.getRowNumber(), row.getStudentId(), "Database error: " + e.getMessage()));
            }
        }

        return CsvUploadResponse.builder()
                .totalRows(request.getRowsToCommit().size())
                .successfulRows(success)
                .failedRows(failed)
                .errors(errors)
                .build();
    }
}
