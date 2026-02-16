package com.secureauth.productservice.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "grr_studies")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GRRStudy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String studyName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gage_id")
    private Gage gage;

    @Column(nullable = false)
    private String partNumber;

    @Column(nullable = false)
    private String gageNumber;
    @Column(nullable = false)
    private String partName;
    @Column(nullable = false)
    private String characteristic;

    @Column(nullable = false)
    private Double lowerSpecification;

    @Column(nullable = false)
    private Double upperSpecification;

    @Column(nullable = false)
    private String units;

    private Integer numberOfAppraisers;
    private Integer numberOfParts;
    private Integer numberOfTrials;

    @Column(columnDefinition = "TEXT")
    private String measurementData; // JSON string of measurements

    // Results
    private Double equipmentVariation;
    private Double appraiserVariation;
    private Double grrValue;
    private Double percentGRR;
    private Integer numberOfDistinctCategories;

    @Enumerated(EnumType.STRING)
    private StudyStatus status;

    @Column(columnDefinition = "TEXT")
    private String notes;

    private LocalDate studyDate;
    private String conductedBy;

    // Company Info (from your GRRForm)
    private String companyName;
    private String reportTitle;
    private String documentNumber;
    private String revisionNumberDate;
    private String pageInfo;

    // Audit fields
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (status == null) {
            status = StudyStatus.PENDING;
        }
        if (studyDate == null) {
            studyDate = LocalDate.now();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // Helper method to calculate GRR status based on percentGRR
    public StudyStatus calculateStatus() {
        if (percentGRR == null) return StudyStatus.PENDING;
        if (percentGRR <= 10) return StudyStatus.PASSED;
        if (percentGRR <= 30) return StudyStatus.MARGINAL;
        return StudyStatus.FAILED;
    }

    public enum StudyStatus {
        PENDING,
        IN_PROGRESS,
        PASSED,
        MARGINAL,
        FAILED,
        CANCELLED
    }
}