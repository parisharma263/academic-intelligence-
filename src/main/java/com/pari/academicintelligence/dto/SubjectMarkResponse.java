package com.pari.academicintelligence.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubjectMarkResponse {

    private Long id;
    private String studentId;
    private String subjectCode;
    private String subjectName;
    private Integer semester;
    private Double marks;
    private String grade;
}
