package com.pari.academicintelligence.dto;

import jakarta.validation.constraints.*;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentUpdateRequest {

    private String name;

    @Email(message = "Invalid email format")
    private String email;

    private String department;

    @Positive(message = "Semester must be positive")
    private Integer semester;

    @PositiveOrZero(message = "CGPA must be non-negative")
    @Max(value = 10, message = "CGPA cannot exceed 10.0")
    private Double currentCgpa;
}
