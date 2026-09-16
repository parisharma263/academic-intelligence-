package com.pari.academicintelligence.controller;

import com.pari.academicintelligence.dto.*;
import com.pari.academicintelligence.service.AcademicRecordService;
import com.pari.academicintelligence.service.SubjectMarkService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/academics")
@RequiredArgsConstructor
public class AcademicRecordController {

    private final AcademicRecordService academicRecordService;
    private final SubjectMarkService subjectMarkService;

    @PostMapping("/{studentId}")
    public ResponseEntity<AcademicRecordResponse> addAcademicRecord(
            @PathVariable String studentId,
            @Valid @RequestBody AcademicRecordRequest request) {
        AcademicRecordResponse response = academicRecordService.addAcademicRecord(studentId, request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/{studentId}")
    public ResponseEntity<List<AcademicRecordResponse>> getAcademicRecords(@PathVariable String studentId) {
        List<AcademicRecordResponse> records = academicRecordService.getAcademicRecords(studentId);
        return ResponseEntity.ok(records);
    }

    @PostMapping("/{studentId}/subject-marks")
    public ResponseEntity<SubjectMarkResponse> addSubjectMark(
            @PathVariable String studentId,
            @Valid @RequestBody SubjectMarkRequest request) {
        SubjectMarkResponse response = subjectMarkService.addSubjectMark(studentId, request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/{studentId}/subject-marks")
    public ResponseEntity<List<SubjectMarkResponse>> getSubjectMarks(@PathVariable String studentId) {
        List<SubjectMarkResponse> marks = subjectMarkService.getSubjectMarks(studentId);
        return ResponseEntity.ok(marks);
    }

    @PostMapping(value = "/upload-csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CsvUploadResponse> uploadAcademicCsv(@RequestParam("file") MultipartFile file) {
        CsvUploadResponse response = academicRecordService.processCsvUpload(file);
        return ResponseEntity.ok(response);
    }
}
