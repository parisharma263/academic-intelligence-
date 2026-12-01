package com.pari.academicintelligence.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "prediction_histories")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PredictionHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @Column(name = "dropout_risk")
    private Double dropoutRisk;

    @Column(name = "placement_probability")
    private Double placementProbability;

    @Column(name = "risk_level")
    private String riskLevel;

    @Column(length = 1000)
    private String recommendation;

    @Column(name = "model_type")
    private String modelType;

    @Column(name = "feature_hash")
    private String featureHash;

    @Column(name = "contributing_factors", length = 2000)
    private String contributingFactors;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
