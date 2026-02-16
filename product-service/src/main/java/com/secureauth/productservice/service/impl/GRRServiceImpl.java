package com.secureauth.productservice.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.secureauth.productservice.dto.GRRRequest;
import com.secureauth.productservice.dto.GRRResponse;
import com.secureauth.productservice.entity.GRRStudy;
import com.secureauth.productservice.entity.Gage;
import com.secureauth.productservice.exception.ResourceNotFoundException;
import com.secureauth.productservice.repository.GRRRepository;
import com.secureauth.productservice.repository.GageRepository;
import com.secureauth.productservice.service.GRRCalculator;
import com.secureauth.productservice.service.GRRService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@Transactional
public class GRRServiceImpl implements GRRService {

    @Autowired
    private GRRRepository grrRepository;

    @Autowired
    private GageRepository gageRepository;

    @Autowired
    private GRRCalculator grrCalculator;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public GRRResponse createGRRStudy(GRRRequest request) {
        log.info("Creating new GR&R study: {}", request.getStudyName());

        // Validate gage exists
        Gage gage = null;
        if (request.getGageId() != null) {
            gage = gageRepository.findById(request.getGageId())
                    .orElseThrow(() -> new ResourceNotFoundException("Gage not found with id: " + request.getGageId()));
        }

        // Validate measurement data
        if (!validateMeasurementData(request)) {
            throw new IllegalArgumentException("Invalid measurement data format");
        }

        // Calculate GRR results
        double tolerance = Math.abs(request.getUpperSpecification() - request.getLowerSpecification());
        Map<String, Object> calculationResults = grrCalculator.calculateGRR(
                request.getMeasurementData(),
                request.getNumberOfAppraisers(),
                request.getNumberOfParts(),
                request.getNumberOfTrials(),
                tolerance
        );

        // Convert measurement data to JSON string
        String measurementDataJson;
        try {
            measurementDataJson = objectMapper.writeValueAsString(request.getMeasurementData());
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize measurement data", e);
        }

        // Create GRR study entity
        GRRStudy grrStudy = GRRStudy.builder()
                .studyName(request.getStudyName())
                .gage(gage)
                .gageNumber(request.getGageNumber())
                .partNumber(request.getPartNumber())
                .partName(request.getPartName())
                .characteristic(request.getCharacteristic())
                .lowerSpecification(request.getLowerSpecification())
                .upperSpecification(request.getUpperSpecification())
                .units(request.getUnits())
                .numberOfAppraisers(request.getNumberOfAppraisers())
                .numberOfParts(request.getNumberOfParts())
                .numberOfTrials(request.getNumberOfTrials())
                .measurementData(measurementDataJson)
                .equipmentVariation((Double) calculationResults.get("equipmentVariation"))
                .appraiserVariation((Double) calculationResults.get("appraiserVariation"))
                .grrValue((Double) calculationResults.get("grrValue"))
                .percentGRR((Double) calculationResults.get("percentGRR"))
                .numberOfDistinctCategories((Integer) calculationResults.get("numberOfDistinctCategories"))
                .status(GRRStudy.StudyStatus.valueOf(calculationResults.get("status").toString()))
                .notes(request.getNotes())
                .studyDate(request.getStudyDate() != null ? request.getStudyDate() : LocalDate.now())
                .conductedBy(request.getConductedBy())
                .companyName(request.getCompanyName())
                .reportTitle(request.getReportTitle())
                .documentNumber(request.getDocumentNumber())
                .revisionNumberDate(request.getRevisionNumberDate())
                .pageInfo(request.getPageInfo())
                .createdAt(LocalDateTime.now())
                .build();

        // Save to database
        GRRStudy savedStudy = grrRepository.save(grrStudy);
        log.info("GR&R study created successfully with ID: {}", savedStudy.getId());

        return mapToGRRResponse(savedStudy);
    }

    @Override
    public GRRResponse getGRRStudyById(Long id) {
        GRRStudy study = grrRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("GR&R study not found with id: " + id));

        // Recalculate detailed results if measurement data exists
        GRRResponse response = mapToGRRResponse(study);
        if (study.getMeasurementData() != null && study.getMeasurementData().length() > 0) {
            try {
                Map<String, Map<String, Map<String, Double>>> measurementData =
                        objectMapper.readValue(study.getMeasurementData(), Map.class);
                double tolerance = Math.abs(study.getUpperSpecification() - study.getLowerSpecification());
                Map<String, Object> calculationResults = grrCalculator.calculateGRR(
                        measurementData,
                        study.getNumberOfAppraisers(),
                        study.getNumberOfParts(),
                        study.getNumberOfTrials(),
                        tolerance
                );

                // Add detailed calculation results to response
                response.setPartVariation((Double) calculationResults.get("partVariation"));
                response.setTotalVariation((Double) calculationResults.get("totalVariation"));
                response.setPercentEV((Double) calculationResults.get("percentEV"));
                response.setPercentAV((Double) calculationResults.get("percentAV"));
                response.setPercentPV((Double) calculationResults.get("percentPV"));
                response.setAverageRange((Double) calculationResults.get("averageRange"));
                response.setXDiff((Double) calculationResults.get("xDiff"));
                response.setRangeOfPartAverages((Double) calculationResults.get("rangeOfPartAverages"));
                response.setK1((Double) calculationResults.get("k1"));
                response.setK2((Double) calculationResults.get("k2"));
                response.setK3((Double) calculationResults.get("k3"));
            } catch (JsonProcessingException e) {
                log.error("Error recalculating GRR results: {}", e.getMessage());
            }
        }

        return response;
    }

    @Override
    public List<GRRResponse> getAllGRRStudies() {
        return grrRepository.findAll().stream()
                .map(this::mapToGRRResponse)
                .collect(Collectors.toList());
    }

    @Override
    public GRRResponse updateGRRStudy(Long id, GRRRequest request) {
        GRRStudy existingStudy = grrRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("GR&R study not found with id: " + id));

        // Update basic fields
        existingStudy.setStudyName(request.getStudyName());
        existingStudy.setGageNumber(request.getGageNumber());
        existingStudy.setPartNumber(request.getPartNumber());
        existingStudy.setPartName(request.getPartName());
        existingStudy.setCharacteristic(request.getCharacteristic());
        existingStudy.setLowerSpecification(request.getLowerSpecification());
        existingStudy.setUpperSpecification(request.getUpperSpecification());
        existingStudy.setUnits(request.getUnits());
        existingStudy.setNotes(request.getNotes());
        existingStudy.setStudyDate(request.getStudyDate());
        existingStudy.setConductedBy(request.getConductedBy());
        existingStudy.setUpdatedAt(LocalDateTime.now());

        // If measurement data changed, recalculate
        if (request.getMeasurementData() != null) {
            try {
                existingStudy.setMeasurementData(objectMapper.writeValueAsString(request.getMeasurementData()));
            } catch (JsonProcessingException e) {
                throw new RuntimeException("Failed to serialize measurement data", e);
            }

            // Recalculate GRR
            double tolerance = Math.abs(request.getUpperSpecification() - request.getLowerSpecification());
            Map<String, Object> calculationResults = grrCalculator.calculateGRR(
                    request.getMeasurementData(),
                    request.getNumberOfAppraisers(),
                    request.getNumberOfParts(),
                    request.getNumberOfTrials(),
                    tolerance
            );

            existingStudy.setEquipmentVariation((Double) calculationResults.get("equipmentVariation"));
            existingStudy.setAppraiserVariation((Double) calculationResults.get("appraiserVariation"));
            existingStudy.setGrrValue((Double) calculationResults.get("grrValue"));
            existingStudy.setPercentGRR((Double) calculationResults.get("percentGRR"));
            existingStudy.setNumberOfDistinctCategories((Integer) calculationResults.get("numberOfDistinctCategories"));
            existingStudy.setStatus(GRRStudy.StudyStatus.valueOf(calculationResults.get("status").toString()));
        }

        GRRStudy updatedStudy = grrRepository.save(existingStudy);
        return mapToGRRResponse(updatedStudy);
    }

    @Override
    public void deleteGRRStudy(Long id) {
        if (!grrRepository.existsById(id)) {
            throw new ResourceNotFoundException("GR&R study not found with id: " + id);
        }
        grrRepository.deleteById(id);
        log.info("GR&R study deleted with ID: {}", id);
    }

    @Override
    public Map<String, Object> calculateGRR(GRRRequest request) {
        double tolerance = Math.abs(request.getUpperSpecification() - request.getLowerSpecification());
        return grrCalculator.calculateGRR(
                request.getMeasurementData(),
                request.getNumberOfAppraisers(),
                request.getNumberOfParts(),
                request.getNumberOfTrials(),
                tolerance
        );
    }

    @Override
    public GRRResponse recalculateGRR(Long studyId) {
        GRRStudy study = grrRepository.findById(studyId)
                .orElseThrow(() -> new ResourceNotFoundException("GR&R study not found with id: " + studyId));

        try {
            // Parse measurement data from JSON
            Map<String, Map<String, Map<String, Double>>> measurementData =
                    objectMapper.readValue(study.getMeasurementData(), Map.class);

            // Recalculate
            double tolerance = Math.abs(study.getUpperSpecification() - study.getLowerSpecification());
            Map<String, Object> calculationResults = grrCalculator.calculateGRR(
                    measurementData,
                    study.getNumberOfAppraisers(),
                    study.getNumberOfParts(),
                    study.getNumberOfTrials(),
                    tolerance
            );

            // Update study with new results
            study.setEquipmentVariation((Double) calculationResults.get("equipmentVariation"));
            study.setAppraiserVariation((Double) calculationResults.get("appraiserVariation"));
            study.setGrrValue((Double) calculationResults.get("grrValue"));
            study.setPercentGRR((Double) calculationResults.get("percentGRR"));
            study.setNumberOfDistinctCategories((Integer) calculationResults.get("numberOfDistinctCategories"));
            study.setStatus(GRRStudy.StudyStatus.valueOf(calculationResults.get("status").toString()));
            study.setUpdatedAt(LocalDateTime.now());

            GRRStudy updatedStudy = grrRepository.save(study);
            return mapToGRRResponse(updatedStudy);

        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to parse measurement data", e);
        }
    }

    @Override
    public List<GRRResponse> getGRRStudiesByGageId(Long gageId) {
        return grrRepository.findByGageId(gageId).stream()
                .map(this::mapToGRRResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<GRRResponse> getGRRStudiesByStatus(GRRStudy.StudyStatus status) {
        return grrRepository.findByStatus(status).stream()
                .map(this::mapToGRRResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<GRRResponse> getGRRStudiesByDateRange(LocalDate startDate, LocalDate endDate) {
        return grrRepository.findByStudyDateBetween(startDate, endDate).stream()
                .map(this::mapToGRRResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<GRRResponse> searchGRRStudies(String searchTerm) {
        return grrRepository.searchStudies(searchTerm).stream()
                .map(this::mapToGRRResponse)
                .collect(Collectors.toList());
    }

    @Override
    public Map<String, Long> getGRRStatistics() {
        Map<String, Long> stats = new HashMap<>();

        stats.put("totalStudies", grrRepository.count());
        stats.put("passedStudies", (long) grrRepository.findPassedStudies().size());
        stats.put("marginalStudies", (long) grrRepository.findMarginalStudies().size());
        stats.put("failedStudies", (long) grrRepository.findFailedStudies().size());

        // Count by status
        for (GRRStudy.StudyStatus status : GRRStudy.StudyStatus.values()) {
            stats.put(status.name().toLowerCase() + "Studies",
                    (long) grrRepository.findByStatus(status).size());
        }

        return stats;
    }

    @Override
    public List<Map<String, Object>> getRecentGRRStudies(int limit) {
        return grrRepository.findAll().stream()
                .sorted((s1, s2) -> s2.getCreatedAt().compareTo(s1.getCreatedAt()))
                .limit(limit)
                .map(study -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", study.getId());
                    map.put("studyName", study.getStudyName());
                    map.put("gageName", study.getGage().getModelNumber());
                    map.put("gageSerial", study.getGage().getSerialNumber());
                    map.put("partNumber", study.getPartNumber());
                    map.put("characteristic", study.getCharacteristic());
                    map.put("percentGRR", study.getPercentGRR());
                    map.put("status", study.getStatus());
                    map.put("studyDate", study.getStudyDate());
                    map.put("createdAt", study.getCreatedAt());
                    return map;
                })
                .collect(Collectors.toList());
    }

    @Override
    public boolean validateMeasurementData(GRRRequest request) {
        if (request.getMeasurementData() == null) return false;

        int expectedAppraisers = request.getNumberOfAppraisers();
        int expectedParts = request.getNumberOfParts();
        int expectedTrials = request.getNumberOfTrials();

        // Check appraiser count
        if (request.getMeasurementData().size() != expectedAppraisers) {
            return false;
        }

        // Check each appraiser has correct number of parts
        for (Map.Entry<String, Map<String, Map<String, Double>>> appraiserEntry :
                request.getMeasurementData().entrySet()) {

            if (appraiserEntry.getValue().size() != expectedParts) {
                return false;
            }

            // Check each part has correct number of trials
            for (Map.Entry<String, Map<String, Double>> partEntry :
                    appraiserEntry.getValue().entrySet()) {

                if (partEntry.getValue().size() != expectedTrials) {
                    return false;
                }
            }
        }

        return true;
    }

    @Override
    public String generateGRRReport(Long studyId) {
        GRRStudy study = grrRepository.findById(studyId)
                .orElseThrow(() -> new ResourceNotFoundException("GR&R study not found"));

        // Generate a simple CSV report
        StringBuilder report = new StringBuilder();
        report.append("GR&R Study Report\n");
        report.append("=================\n\n");
        report.append("Study Name: ").append(study.getStudyName()).append("\n");
        report.append("Gage: ").append(study.getGage().getModelNumber())
                .append(" (").append(study.getGage().getSerialNumber()).append(")\n");
        report.append("Part Number: ").append(study.getPartNumber()).append("\n");
        report.append("Characteristic: ").append(study.getCharacteristic()).append("\n");
        report.append("Specification: ").append(study.getLowerSpecification())
                .append(" - ").append(study.getUpperSpecification())
                .append(" ").append(study.getUnits()).append("\n");
        report.append("Tolerance: ").append(Math.abs(study.getUpperSpecification() - study.getLowerSpecification()))
                .append("\n\n");

        report.append("Study Parameters:\n");
        report.append("  Appraisers: ").append(study.getNumberOfAppraisers()).append("\n");
        report.append("  Parts: ").append(study.getNumberOfParts()).append("\n");
        report.append("  Trials: ").append(study.getNumberOfTrials()).append("\n\n");

        report.append("Results:\n");
        report.append("  Equipment Variation (EV): ").append(study.getEquipmentVariation()).append("\n");
        report.append("  Appraiser Variation (AV): ").append(study.getAppraiserVariation()).append("\n");
        report.append("  GR&R Value: ").append(study.getGrrValue()).append("\n");
        report.append("  % GR&R: ").append(study.getPercentGRR()).append("%\n");
        report.append("  Number of Distinct Categories (NDC): ").append(study.getNumberOfDistinctCategories()).append("\n");
        report.append("  Status: ").append(study.getStatus()).append("\n\n");

        report.append("Interpretation:\n");
        report.append("  ").append(study.getPercentGRR()).append("% GR&R indicates ");
        if (study.getPercentGRR() <= 10) {
            report.append("an EXCELLENT measurement system.\n");
        } else if (study.getPercentGRR() <= 30) {
            report.append("a MARGINAL measurement system that may be acceptable.\n");
        } else {
            report.append("an UNACCEPTABLE measurement system that requires improvement.\n");
        }

        report.append("\nGenerated on: ").append(LocalDateTime.now()).append("\n");

        return report.toString();
    }

    // Helper method to map entity to response DTO
    // Helper method to map entity to response DTO
    private GRRResponse mapToGRRResponse(GRRStudy study) {
        try {
            Map<String, Map<String, Map<String, Double>>> measurementData =
                    study.getMeasurementData() != null ?
                            objectMapper.readValue(study.getMeasurementData(), Map.class) : null;

            return GRRResponse.builder()
                    .id(study.getId())
                    .studyName(study.getStudyName())
                    .gageId(study.getGage() != null ? study.getGage().getId() : null) // Check for null
                    .gageNumber(study.getGageNumber()) // ADD THIS
                    .gageSerialNumber(study.getGage() != null ? study.getGage().getSerialNumber() : null) // Check for null
                    .gageModelNumber(study.getGage() != null ? study.getGage().getModelNumber() : null) // Check for null
                    .gageTypeName(study.getGage() != null && study.getGage().getGageType() != null ?
                            study.getGage().getGageType().getName() : null) // Check for null
                    .partNumber(study.getPartNumber())
                    .partName(study.getPartName()) // ADD THIS
                    .characteristic(study.getCharacteristic())
                    .lowerSpecification(study.getLowerSpecification())
                    .upperSpecification(study.getUpperSpecification())
                    .units(study.getUnits())
                    .numberOfAppraisers(study.getNumberOfAppraisers())
                    .numberOfParts(study.getNumberOfParts())
                    .numberOfTrials(study.getNumberOfTrials())
                    .equipmentVariation(study.getEquipmentVariation())
                    .appraiserVariation(study.getAppraiserVariation())
                    .grrValue(study.getGrrValue())
                    .percentGRR(study.getPercentGRR())
                    .numberOfDistinctCategories(study.getNumberOfDistinctCategories())
                    .status(study.getStatus())
                    .notes(study.getNotes())
                    .measurementData(measurementData)
                    .companyName(study.getCompanyName())
                    .reportTitle(study.getReportTitle())
                    .documentNumber(study.getDocumentNumber())
                    .revisionNumberDate(study.getRevisionNumberDate())
                    .pageInfo(study.getPageInfo())
                    .studyDate(study.getStudyDate())
                    .conductedBy(study.getConductedBy())
                    .createdAt(study.getCreatedAt())
                    .updatedAt(study.getUpdatedAt())
                    .build();

        } catch (JsonProcessingException e) {
            log.error("Error mapping GRR study to response: {}", e.getMessage());
            throw new RuntimeException("Failed to map GRR study data");
        }
    }
}