package com.pari.academicintelligence.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AcademicRecordRequest {

    @NotNull(message = "Semester is required")
    @Min(value = 1, message = "Semester must be at least 1")
    @Max(value = 12, message = "Semester cannot exceed 12")
    private Integer semester;

    @NotNull(message = "SGPA is required")
    @DecimalMin(value = "0.0", message = "SGPA must be at least 0.0")
    @DecimalMax(value = "10.0", message = "SGPA cannot exceed 10.0")
    private Double sgpa;

    @NotNull(message = "Total credits is required")
    @Min(value = 0, message = "Total credits cannot be negative")
    private Integer totalCredits;

    @NotNull(message = "Earned credits is required")
    @Min(value = 0, message = "Earned credits cannot be negative")
    private Integer earnedCredits;
}
