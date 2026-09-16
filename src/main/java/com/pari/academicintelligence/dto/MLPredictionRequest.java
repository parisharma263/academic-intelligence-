package com.pari.academicintelligence.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MLPredictionRequest {

    @NotBlank(message = "Student ID is required")
    private String studentId;

    @NotNull(message = "Current CGPA is required")
    @DecimalMin(value = "0.0", message = "CGPA must be at least 0.0")
    @DecimalMax(value = "10.0", message = "CGPA cannot exceed 10.0")
    private Double currentCgpa;

    @NotNull(message = "Attendance percentage is required")
    @DecimalMin(value = "0.0", message = "Attendance percentage must be at least 0.0")
    @DecimalMax(value = "100.0", message = "Attendance percentage cannot exceed 100.0")
    private Double attendancePercentage;

    @NotNull(message = "Backlog count is required")
    @Min(value = 0, message = "Backlog count cannot be negative")
    private Integer backlogCount;

    @NotNull(message = "Semester is required")
    @Min(value = 1, message = "Semester must be at least 1")
    @Max(value = 12, message = "Semester cannot exceed 12")
    private Integer semester;

    @Min(value = 0, message = "Total credits cannot be negative")
    private Integer totalCredits;

    @Min(value = 0, message = "Earned credits cannot be negative")
    private Integer earnedCredits;

    @DecimalMin(value = "0.0", message = "Average subject marks must be at least 0.0")
    private Double averageSubjectMarks;
}
