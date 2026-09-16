package com.pari.academicintelligence.dto;

import jakarta.validation.constraints.*;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentCreateRequest {

    @NotBlank(message = "Student ID is required")
    private String studentId;

    @NotBlank(message = "Name is required")
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    @NotBlank(message = "Department is required")
    private String department;

    @NotNull(message = "Semester is required")
    @Positive(message = "Semester must be positive")
    private Integer semester;

    @NotNull(message = "CGPA is required")
    @PositiveOrZero(message = "CGPA must be non-negative")
    @Max(value = 10, message = "CGPA cannot exceed 10.0")
    private Double currentCgpa;
}
