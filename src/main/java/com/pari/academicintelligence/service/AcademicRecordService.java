package com.pari.academicintelligence.service;

import com.pari.academicintelligence.dto.AcademicRecordRequest;
import com.pari.academicintelligence.dto.AcademicRecordResponse;
import com.pari.academicintelligence.dto.CsvUploadResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface AcademicRecordService {

    AcademicRecordResponse addAcademicRecord(String studentIdentifier, AcademicRecordRequest request);

    List<AcademicRecordResponse> getAcademicRecords(String studentIdentifier);

    CsvUploadResponse processCsvUpload(MultipartFile file);
}
