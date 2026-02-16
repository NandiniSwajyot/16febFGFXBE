package com.secureauth.productservice.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GRRRequest {

    @NotBlank(message = "Study name is required")
    private String studyName;


    private Long gageId;

    @NotBlank(message = "Part number is required")
    private String partNumber;

    @NotBlank(message = "Gage number is required")
    private String gageNumber;

    @NotBlank(message = "Part name is required") // <-- ADD THIS FIELD
    private String partName;

    @NotBlank(message = "Characteristic is required")
    private String characteristic;

    @NotNull(message = "Lower specification is required")
    private Double lowerSpecification;

    @NotNull(message = "Upper specification is required")
    private Double upperSpecification;

    @NotBlank(message = "Units are required")
    private String units;

    @NotNull(message = "Number of appraisers is required")
    @Min(value = 1, message = "At least 1 appraiser is required")
    @Max(value = 10, message = "Maximum 10 appraisers allowed")
    private Integer numberOfAppraisers;

    @NotNull(message = "Number of parts is required")
    @Min(value = 1, message = "At least 1 part is required")
    @Max(value = 50, message = "Maximum 50 parts allowed")
    private Integer numberOfParts;

    @NotNull(message = "Number of trials is required")
    @Min(value = 1, message = "At least 1 trial is required")
    @Max(value = 10, message = "Maximum 10 trials allowed")
    private Integer numberOfTrials;

    // Measurement data structure
    // Format: Map<AppraiserNumber, Map<PartNumber, Map<TrialNumber, Value>>>
    // Example: {"1": {"1": {"1": 5.25, "2": 5.26, "3": 5.24}, "2": {...}}}
    private Map<String, Map<String, Map<String, Double>>> measurementData;

    // Company Info (from your GRRForm)
    private String companyName;
    private String reportTitle;
    private String documentNumber;
    private String revisionNumberDate;
    private String pageInfo;

    private String notes;
    private LocalDate studyDate;
    private String conductedBy;

    // Optional calculated results (if calculated on frontend)
    private Double equipmentVariation;
    private Double appraiserVariation;
    private Double grrValue;
    private Double percentGRR;
    private Integer numberOfDistinctCategories;
}