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
public class IngestionPreviewResponse {
    private int totalRows;
    private int validRowCount;
    private int invalidRowCount;
    private List<PreviewRow> rows;
    private List<CsvRowError> errors;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PreviewRow {
        private int rowNumber;
        private String studentId;
        private String name;
        private String email;
        private String department;
        private Integer semester;
        private Double cgpa;
        private Double attendance;
        private Integer backlogs;
        private Integer totalCredits;
        private Integer earnedCredits;
        private boolean valid;
        private String errorMessage;
    }
}
