package com.pari.academicintelligence.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WeakSubjectResponse {
    private String subjectCode;
    private String subjectName;
    private Integer semester;
    private Double marks;
    private String grade;
    private Double attendancePercentage;
    private String weaknessSeverity; // CRITICAL, MODERATE, LOW
    private String recommendedAction;
}
