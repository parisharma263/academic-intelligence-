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
public class CorrelationResponse {
    private Double pearsonCorrelation;
    private String correlationInterpretation;
    private Integer sampleSize;
    private List<DataPoint> dataPoints;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DataPoint {
        private String studentId;
        private String name;
        private Double attendancePercentage;
        private Double cgpa;
        private String riskLevel;
        private String department;
    }
}
