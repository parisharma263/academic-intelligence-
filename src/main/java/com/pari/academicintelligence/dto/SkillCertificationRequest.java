package com.pari.academicintelligence.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SkillCertificationRequest {

    @NotBlank(message = "Skill name is required")
    private String skillName;

    @NotBlank(message = "Certification name is required")
    private String certificationName;

    @NotNull(message = "Certification date is required")
    private LocalDate certificationDate;
}
