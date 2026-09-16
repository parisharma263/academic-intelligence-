package com.pari.academicintelligence.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PredictionHistoryResponse {

    private String studentId;
    private Double dropoutRisk;
    private Double placementProbability;
    private String riskLevel;
    private String recommendation;
    private LocalDateTime createdAt;
}
