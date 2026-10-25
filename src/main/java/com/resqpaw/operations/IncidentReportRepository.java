package com.resqpaw.operations;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface IncidentReportRepository extends JpaRepository<IncidentReport, Long> {

    List<IncidentReport> findByReporterEmailOrderByCreatedAtDesc(String reporterEmail);

    List<IncidentReport> findAllByOrderByCreatedAtDesc();

    List<IncidentReport> findByStatusNotOrderByCreatedAtDesc(IncidentStatus status);

    long countByStatus(IncidentStatus status);

    long countByCreatedAtGreaterThanEqual(Instant cutoff);
}
