package com.pari.academicintelligence.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminAccountCreateRequest {

    @NotBlank(message = "Role is required (STUDENT or FACULTY)")
    private String role;

    @NotBlank(message = "Username or Roll Number is required")
    private String username;

    @NotBlank(message = "Full Name is required")
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    private String email;

    @NotBlank(message = "Password is required")
    private String password;

    private String department;
    private Integer semester;
    private Double currentCgpa;
    private Double attendancePercentage;
}
