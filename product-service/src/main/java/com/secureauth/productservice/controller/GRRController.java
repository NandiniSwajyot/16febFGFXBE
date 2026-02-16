package com.secureauth.productservice.controller;

import com.secureauth.productservice.dto.GRRRequest;
import com.secureauth.productservice.dto.GRRResponse;
import com.secureauth.productservice.entity.GRRStudy;
import com.secureauth.productservice.service.GRRService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/grr")
public class GRRController {

    @Autowired
    private GRRService grrService;

    // =============== CRUD OPERATIONS ===============

    @PostMapping
    public ResponseEntity<GRRResponse> createGRRStudy(@Valid @RequestBody GRRRequest request) {
        try {
            log.info("Creating GR&R study: {}", request.getStudyName());
            GRRResponse response = grrService.createGRRStudy(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (Exception e) {
            log.error("Error creating GR&R study: {}", e.getMessage());
            return ResponseEntity.badRequest().build();
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<GRRResponse> getGRRStudyById(@PathVariable Long id) {
        try {
            GRRResponse response = grrService.getGRRStudyById(id);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping
    public ResponseEntity<List<GRRResponse>> getAllGRRStudies() {
        List<GRRResponse> studies = grrService.getAllGRRStudies();
        return ResponseEntity.ok(studies);
    }

    @PutMapping("/{id}")
    public ResponseEntity<GRRResponse> updateGRRStudy(
            @PathVariable Long id,
            @Valid @RequestBody GRRRequest request) {
        try {
            GRRResponse response = grrService.updateGRRStudy(id, request);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteGRRStudy(@PathVariable Long id) {
        try {
            grrService.deleteGRRStudy(id);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    // =============== CALCULATION OPERATIONS ===============

    @PostMapping("/calculate")
    public ResponseEntity<Map<String, Object>> calculateGRR(@Valid @RequestBody GRRRequest request) {
        try {
            Map<String, Object> results = grrService.calculateGRR(request);
            return ResponseEntity.ok(results);
        } catch (Exception e) {
            log.error("Error calculating GR&R: {}", e.getMessage());
            return ResponseEntity.badRequest().build();
        }
    }

    @PostMapping("/{id}/recalculate")
    public ResponseEntity<GRRResponse> recalculateGRR(@PathVariable Long id) {
        try {
            GRRResponse response = grrService.recalculateGRR(id);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // =============== QUERY OPERATIONS ===============

    @GetMapping("/gage/{gageId}")
    public ResponseEntity<List<GRRResponse>> getGRRStudiesByGage(@PathVariable Long gageId) {
        try {
            List<GRRResponse> studies = grrService.getGRRStudiesByGageId(gageId);
            return ResponseEntity.ok(studies);
        } catch (Exception e) {
            return ResponseEntity.ok(List.of());
        }
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<List<GRRResponse>> getGRRStudiesByStatus(
            @PathVariable GRRStudy.StudyStatus status) {
        List<GRRResponse> studies = grrService.getGRRStudiesByStatus(status);
        return ResponseEntity.ok(studies);
    }

    @GetMapping("/search")
    public ResponseEntity<List<GRRResponse>> searchGRRStudies(@RequestParam String query) {
        List<GRRResponse> studies = grrService.searchGRRStudies(query);
        return ResponseEntity.ok(studies);
    }

    @GetMapping("/date-range")
    public ResponseEntity<List<GRRResponse>> getGRRStudiesByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        List<GRRResponse> studies = grrService.getGRRStudiesByDateRange(startDate, endDate);
        return ResponseEntity.ok(studies);
    }

    // =============== STATISTICAL OPERATIONS ===============

    @GetMapping("/statistics")
    public ResponseEntity<Map<String, Long>> getGRRStatistics() {
        Map<String, Long> stats = grrService.getGRRStatistics();
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/recent")
    public ResponseEntity<List<Map<String, Object>>> getRecentGRRStudies(
            @RequestParam(defaultValue = "10") int limit) {
        List<Map<String, Object>> studies = grrService.getRecentGRRStudies(limit);
        return ResponseEntity.ok(studies);
    }

    // =============== VALIDATION ===============

    @PostMapping("/validate")
    public ResponseEntity<Boolean> validateMeasurementData(@Valid @RequestBody GRRRequest request) {
        boolean isValid = grrService.validateMeasurementData(request);
        return ResponseEntity.ok(isValid);
    }

    // =============== REPORT GENERATION ===============

    @GetMapping("/{id}/report")
    public ResponseEntity<String> generateGRRReport(@PathVariable Long id) {
        try {
            String report = grrService.generateGRRReport(id);
            return ResponseEntity.ok()
                    .header("Content-Type", "text/plain")
                    .header("Content-Disposition", "attachment; filename=grr-report-" + id + ".txt")
                    .body(report);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    // =============== ENUM ENDPOINTS ===============

    @GetMapping("/enums/study-statuses")
    public ResponseEntity<GRRStudy.StudyStatus[]> getStudyStatuses() {
        return ResponseEntity.ok(GRRStudy.StudyStatus.values());
    }

    // =============== HEALTH CHECK ===============

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> healthCheck() {
        Map<String, String> health = Map.of(
                "status", "OK",
                "timestamp", LocalDate.now().toString(),
                "service", "GR&R Management Service"
        );
        return ResponseEntity.ok(health);
    }
}