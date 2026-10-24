package com.pari.academicintelligence.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EarlyWarningStudentResponse {
    private Long id;
    private String studentId;
    private String name;
    private String email;
    private String department;
    private Integer semester;
    private Double currentCgpa;
    private Double attendancePercentage;
    private Integer backlogCount;
    private Double dropoutRisk;
    private Double placementProbability;
    private String riskLevel; // HIGH, MODERATE, LOW
    private String primaryRiskFactor;
    private String recommendedIntervention;
}
