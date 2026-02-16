package com.secureauth.productservice.service;

import com.secureauth.productservice.dto.GRRRequest;
import com.secureauth.productservice.dto.GRRResponse;
import com.secureauth.productservice.entity.GRRStudy;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface GRRService {

    // CRUD Operations
    GRRResponse createGRRStudy(GRRRequest request);
    GRRResponse getGRRStudyById(Long id);
    List<GRRResponse> getAllGRRStudies();
    GRRResponse updateGRRStudy(Long id, GRRRequest request);
    void deleteGRRStudy(Long id);

    // Calculation Operations
    Map<String, Object> calculateGRR(GRRRequest request);
    GRRResponse recalculateGRR(Long studyId);

    // Query Operations
    List<GRRResponse> getGRRStudiesByGageId(Long gageId);
    List<GRRResponse> getGRRStudiesByStatus(GRRStudy.StudyStatus status);
    List<GRRResponse> getGRRStudiesByDateRange(LocalDate startDate, LocalDate endDate);
    List<GRRResponse> searchGRRStudies(String searchTerm);

    // Statistical Operations
    Map<String, Long> getGRRStatistics();
    List<Map<String, Object>> getRecentGRRStudies(int limit);

    // Validation
    boolean validateMeasurementData(GRRRequest request);

    // Export Operations
    String generateGRRReport(Long studyId);
}