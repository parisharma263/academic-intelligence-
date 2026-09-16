package com.pari.academicintelligence.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CsvUploadResponse {

    private int totalRows;
    private int successfulRows;
    private int failedRows;
    private List<CsvRowError> errors;
}
