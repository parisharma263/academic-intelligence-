package com.pari.academicintelligence.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "academic_records")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AcademicRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    private Integer semester;

    private Double sgpa;

    @Column(name = "total_credits")
    private Integer totalCredits;

    @Column(name = "earned_credits")
    private Integer earnedCredits;
}
