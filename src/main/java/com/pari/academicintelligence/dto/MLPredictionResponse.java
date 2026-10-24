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
public class MLPredictionResponse {

    private String studentId;
    private Double dropoutRisk;
    private Double placementProbability;
    private String riskLevel;
    private String recommendation;
    private String modelType;
    private List<String> contributingFactors;
}
