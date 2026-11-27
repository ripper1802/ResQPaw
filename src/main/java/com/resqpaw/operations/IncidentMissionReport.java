package com.resqpaw.operations;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "incident_mission_reports")
public class IncidentMissionReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "deployment_id", nullable = false)
    private IncidentDeployment deployment;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private IncidentStatus status;

    @Column(name = "report_text", nullable = false, length = 2000)
    private String reportText;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected IncidentMissionReport() {
    }

    public IncidentMissionReport(IncidentDeployment deployment, IncidentStatus status, String reportText) {
        this.deployment = deployment;
        this.status = status;
        this.reportText = reportText;
    }

    @PrePersist
    void setCreatedAt() {
        createdAt = Instant.now();
    }

    public IncidentStatus getStatus() {
        return status;
    }

    public String getReportText() {
        return reportText;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
