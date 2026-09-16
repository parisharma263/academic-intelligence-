package com.pari.academicintelligence.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BacklogResponse {

    private Long id;
    private String studentId;
    private String subjectCode;
    private String subjectName;
    private Integer semester;
    private String status;
}
