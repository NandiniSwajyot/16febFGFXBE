package com.secureauth.productservice.repository;

import com.secureauth.productservice.entity.GRRStudy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface GRRRepository extends JpaRepository<GRRStudy, Long> {

    List<GRRStudy> findByGageId(Long gageId);

    List<GRRStudy> findByStatus(GRRStudy.StudyStatus status);

    List<GRRStudy> findByStudyDateBetween(LocalDate startDate, LocalDate endDate);

    List<GRRStudy> findByPartNumberContainingIgnoreCase(String partNumber);

    List<GRRStudy> findByCharacteristicContainingIgnoreCase(String characteristic);

    @Query("SELECT g FROM GRRStudy g WHERE g.percentGRR <= 10 AND g.status = 'PASSED'")
    List<GRRStudy> findPassedStudies();

    @Query("SELECT g FROM GRRStudy g WHERE g.percentGRR > 10 AND g.percentGRR <= 30 AND g.status = 'MARGINAL'")
    List<GRRStudy> findMarginalStudies();

    @Query("SELECT g FROM GRRStudy g WHERE g.percentGRR > 30 AND g.status = 'FAILED'")
    List<GRRStudy> findFailedStudies();

    @Query("SELECT COUNT(g) FROM GRRStudy g WHERE g.gage.id = :gageId")
    Long countByGageId(@Param("gageId") Long gageId);

    @Query("SELECT g FROM GRRStudy g WHERE " +
            "g.studyName LIKE %:searchTerm% OR " +
            "g.partNumber LIKE %:searchTerm% OR " +
            "g.characteristic LIKE %:searchTerm%")
    List<GRRStudy> searchStudies(@Param("searchTerm") String searchTerm);
}