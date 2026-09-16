package com.pari.academicintelligence.service.impl;

import com.pari.academicintelligence.dto.AcademicRecordRequest;
import com.pari.academicintelligence.dto.AcademicRecordResponse;
import com.pari.academicintelligence.dto.CsvRowError;
import com.pari.academicintelligence.dto.CsvUploadResponse;
import com.pari.academicintelligence.entity.AcademicRecord;
import com.pari.academicintelligence.entity.Student;
import com.pari.academicintelligence.exception.InvalidCsvException;
import com.pari.academicintelligence.exception.CsvValidationException;
import com.pari.academicintelligence.repository.AcademicRecordRepository;
import com.pari.academicintelligence.repository.StudentRepository;
import com.pari.academicintelligence.security.StudentAccessValidator;
import com.pari.academicintelligence.service.AcademicRecordService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class AcademicRecordServiceImpl implements AcademicRecordService {

    private final AcademicRecordRepository academicRecordRepository;
    private final StudentRepository studentRepository;
    private final StudentAccessValidator accessValidator;

    @Override
    @Transactional
    public AcademicRecordResponse addAcademicRecord(String studentIdentifier, AcademicRecordRequest request) {
        Student student = accessValidator.findStudentAndVerifyAccess(studentIdentifier);

        AcademicRecord record = AcademicRecord.builder()
                .student(student)
                .semester(request.getSemester())
                .sgpa(request.getSgpa())
                .totalCredits(request.getTotalCredits())
                .earnedCredits(request.getEarnedCredits())
                .build();

        AcademicRecord savedRecord = academicRecordRepository.save(record);
        return mapToResponse(savedRecord);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AcademicRecordResponse> getAcademicRecords(String studentIdentifier) {
        Student student = accessValidator.findStudentAndVerifyAccess(studentIdentifier);
        List<AcademicRecord> records = academicRecordRepository.findByStudentIdOrderBySemesterAsc(student.getId());
        return records.stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public CsvUploadResponse processCsvUpload(MultipartFile file) {
        accessValidator.verifyFacultyOrAdmin();

        if (file == null || file.isEmpty()) {
            throw new InvalidCsvException("Uploaded file is empty");
        }

        String filename = file.getOriginalFilename();
        if (filename != null && !filename.toLowerCase().endsWith(".csv")) {
            throw new InvalidCsvException("Uploaded file is not a CSV file");
        }

        List<CsvRowError> errors = new ArrayList<>();
        int totalRows = 0;
        int successfulRows = 0;
        int failedRows = 0;

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String headerLine = reader.readLine();
            if (headerLine == null || headerLine.isBlank()) {
                throw new InvalidCsvException("CSV file contains no headers or data");
            }

            List<String> headers = Arrays.stream(headerLine.split(","))
                    .map(h -> h.trim().toLowerCase().replace("_", ""))
                    .toList();

            int studentIdIdx = headers.indexOf("studentid");
            int semesterIdx = headers.indexOf("semester");
            int sgpaIdx = headers.indexOf("sgpa");
            int totalCreditsIdx = headers.indexOf("totalcredits");
            int earnedCreditsIdx = headers.indexOf("earnedcredits");

            if (studentIdIdx == -1 || semesterIdx == -1 || sgpaIdx == -1 || totalCreditsIdx == -1 || earnedCreditsIdx == -1) {
                throw new CsvValidationException("Missing required CSV columns: studentId, semester, sgpa, totalCredits, earnedCredits");
            }

            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) {
                    continue;
                }
                totalRows++;

                String[] columns = line.split(",", -1);
                if (columns.length <= Math.max(studentIdIdx, Math.max(semesterIdx, Math.max(sgpaIdx, Math.max(totalCreditsIdx, earnedCreditsIdx))))) {
                    failedRows++;
                    errors.add(new CsvRowError(lineNumber, "N/A", "Row has insufficient columns"));
                    continue;
                }

                String studentIdStr = columns[studentIdIdx].trim();
                String semesterStr = columns[semesterIdx].trim();
                String sgpaStr = columns[sgpaIdx].trim();
                String totalCreditsStr = columns[totalCreditsIdx].trim();
                String earnedCreditsStr = columns[earnedCreditsIdx].trim();

                if (studentIdStr.isEmpty()) {
                    failedRows++;
                    errors.add(new CsvRowError(lineNumber, studentIdStr, "Student ID cannot be empty"));
                    continue;
                }

                try {
                    int semester = Integer.parseInt(semesterStr);
                    double sgpa = Double.parseDouble(sgpaStr);
                    int totalCredits = Integer.parseInt(totalCreditsStr);
                    int earnedCredits = Integer.parseInt(earnedCreditsStr);

                    if (semester < 1 || semester > 12) {
                        failedRows++;
                        errors.add(new CsvRowError(lineNumber, studentIdStr, "Semester must be between 1 and 12"));
                        continue;
                    }
                    if (sgpa < 0.0 || sgpa > 10.0) {
                        failedRows++;
                        errors.add(new CsvRowError(lineNumber, studentIdStr, "SGPA must be between 0.0 and 10.0"));
                        continue;
                    }
                    if (totalCredits < 0 || earnedCredits < 0) {
                        failedRows++;
                        errors.add(new CsvRowError(lineNumber, studentIdStr, "Credits cannot be negative"));
                        continue;
                    }

                    Optional<Student> studentOpt = studentRepository.findByStudentId(studentIdStr);
                    if (studentOpt.isEmpty()) {
                        try {
                            Long numId = Long.parseLong(studentIdStr);
                            studentOpt = studentRepository.findById(numId);
                        } catch (NumberFormatException ignored) {
                        }
                    }

                    if (studentOpt.isEmpty()) {
                        failedRows++;
                        errors.add(new CsvRowError(lineNumber, studentIdStr, "Student not found in system"));
                        continue;
                    }

                    Student student = studentOpt.get();
                    AcademicRecord record = AcademicRecord.builder()
                            .student(student)
                            .semester(semester)
                            .sgpa(sgpa)
                            .totalCredits(totalCredits)
                            .earnedCredits(earnedCredits)
                            .build();

                    academicRecordRepository.save(record);
                    successfulRows++;

                } catch (NumberFormatException e) {
                    failedRows++;
                    errors.add(new CsvRowError(lineNumber, studentIdStr, "Invalid numeric value in row fields"));
                }
            }

        } catch (InvalidCsvException | CsvValidationException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error reading CSV file", e);
            throw new InvalidCsvException("Failed to read CSV file: " + e.getMessage());
        }

        return CsvUploadResponse.builder()
                .totalRows(totalRows)
                .successfulRows(successfulRows)
                .failedRows(failedRows)
                .errors(errors)
                .build();
    }

    private AcademicRecordResponse mapToResponse(AcademicRecord record) {
        return AcademicRecordResponse.builder()
                .id(record.getId())
                .studentId(record.getStudent().getStudentId())
                .semester(record.getSemester())
                .sgpa(record.getSgpa())
                .totalCredits(record.getTotalCredits())
                .earnedCredits(record.getEarnedCredits())
                .build();
    }
}
