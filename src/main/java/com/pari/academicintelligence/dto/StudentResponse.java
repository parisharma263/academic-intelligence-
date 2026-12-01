package com.pari.academicintelligence.dto;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentResponse {
    private Long id;
    private String studentId;
    private String name;
    private String email;
    private String department;
    private Integer semester;
    private Double currentCgpa;
    private String counselingNote;
    private LocalDateTime counselingUpdatedAt;
}
