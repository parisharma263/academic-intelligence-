package com.pari.academicintelligence.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnalyticsOverviewResponse {
    private Long totalStudents;
    private Double averageCgpa;
    private Double averageAttendance;
    private Long highRiskCount;
    private Long moderateRiskCount;
    private Long lowRiskCount;
    private Long activeBacklogsTotal;
    private Map<String, Double> departmentAverageCgpa;
    private Map<String, Long> departmentStudentCounts;
    private Map<String, Long> riskDistribution;
}
