package com.secureauth.productservice.dto;

import com.secureauth.productservice.entity.GRRStudy;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GRRResponse {

    private Long id;
    private String studyName;

    // Gage Info
    private Long gageId;
    private String gageSerialNumber;
    private String gageModelNumber;
    private String gageTypeName;
    private String gageNumber;
    private String partName;
    // Part Info
    private String partNumber;
    private String characteristic;
    private Double lowerSpecification;
    private Double upperSpecification;
    private String units;
    private Double tolerance;

    // Study Parameters
    private Integer numberOfAppraisers;
    private Integer numberOfParts;
    private Integer numberOfTrials;

    // Results
    private Double equipmentVariation;
    private Double appraiserVariation;
    private Double grrValue;
    private Double partVariation;
    private Double totalVariation;
    private Double percentEV;
    private Double percentAV;
    private Double percentGRR;
    private Double percentPV;
    private Integer numberOfDistinctCategories;
    private Double averageRange;
    private Double xDiff;
    private Double rangeOfPartAverages;
    private Double k1;
    private Double k2;
    private Double k3;
    private GRRStudy.StudyStatus status;
    private String statusMessage;

    // Company Info
    private String companyName;
    private String reportTitle;
    private String documentNumber;
    private String revisionNumberDate;
    private String pageInfo;

    // Additional Info
    private String notes;
    private LocalDate studyDate;
    private String conductedBy;

    // Measurement data (can be excluded for list views)
    private Map<String, Map<String, Map<String, Double>>> measurementData;

    // Audit Info
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Helper method to generate status message
    public String getStatusMessage() {
        if (percentGRR == null) return "Pending calculation";
        if (percentGRR <= 10) return "Excellent measurement system";
        if (percentGRR <= 30) return "Marginal - may be acceptable";
        return "Unacceptable - requires improvement";
    }

    // Helper method to get tolerance
    public Double getTolerance() {
        if (upperSpecification != null && lowerSpecification != null) {
            return Math.abs(upperSpecification - lowerSpecification);
        }
        return null;
    }
}