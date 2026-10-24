package com.pari.academicintelligence.controller;

import com.pari.academicintelligence.dto.CsvUploadResponse;
import com.pari.academicintelligence.dto.IngestionCommitRequest;
import com.pari.academicintelligence.dto.IngestionPreviewResponse;
import com.pari.academicintelligence.service.IngestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/ingestion")
@RequiredArgsConstructor
public class IngestionController {

    private final IngestionService ingestionService;

    @GetMapping("/template")
    public ResponseEntity<String> downloadTemplate() {
        String csv = ingestionService.getCsvTemplate();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"student_academic_template.csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    @PostMapping(value = "/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<IngestionPreviewResponse> previewCsv(@RequestParam("file") MultipartFile file) {
        IngestionPreviewResponse response = ingestionService.previewCsv(file);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/commit")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<CsvUploadResponse> commitBatch(@RequestBody IngestionCommitRequest request) {
        CsvUploadResponse response = ingestionService.commitBatch(request);
        return ResponseEntity.ok(response);
    }
}
