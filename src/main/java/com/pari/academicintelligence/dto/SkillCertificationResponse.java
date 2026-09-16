package com.pari.academicintelligence.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SkillCertificationResponse {

    private Long id;
    private String studentId;
    private String skillName;
    private String certificationName;
    private LocalDate certificationDate;
}
