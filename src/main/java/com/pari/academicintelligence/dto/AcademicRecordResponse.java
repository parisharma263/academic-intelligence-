package com.pari.academicintelligence.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AcademicRecordResponse {

    private Long id;
    private String studentId;
    private Integer semester;
    private Double sgpa;
    private Integer totalCredits;
    private Integer earnedCredits;
}
