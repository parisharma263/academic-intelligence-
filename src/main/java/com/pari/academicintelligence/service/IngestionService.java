package com.pari.academicintelligence.service;

import com.pari.academicintelligence.dto.CsvUploadResponse;
import com.pari.academicintelligence.dto.IngestionCommitRequest;
import com.pari.academicintelligence.dto.IngestionPreviewResponse;
import org.springframework.web.multipart.MultipartFile;

public interface IngestionService {
    String getCsvTemplate();
    IngestionPreviewResponse previewCsv(MultipartFile file);
    CsvUploadResponse commitBatch(IngestionCommitRequest request);
}
