package com.resqpaw.operations;

import jakarta.persistence.Column;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Entity
@Table(name = "incident_reports")
public class IncidentReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reporter_email", nullable = false, length = 254)
    private String reporterEmail;

    @Column(name = "reporter_name", nullable = false, length = 80)
    private String reporterName;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    @Column(name = "photo_data")
    private byte[] photoData;

    @Column(name = "photo_content_type", length = 100)
    private String photoContentType;

    @Enumerated(EnumType.STRING)
    @Column(name = "incident_type", length = 24)
    private IncidentType incidentType = IncidentType.STRAY_SIGHTING;

    @Enumerated(EnumType.STRING)
    @Column(length = 16)
    private IncidentUrgency urgency = IncidentUrgency.MEDIUM;

    @Column(name = "reported_species", length = 80)
    private String reportedSpecies;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private IncidentStatus status = IncidentStatus.PENDING;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "dispatched_at")
    private Instant dispatchedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @OneToMany(mappedBy = "incident", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<IncidentStatusEvent> statusHistory = new ArrayList<>();

    protected IncidentReport() {
    }

    public IncidentReport(
            String reporterEmail,
            String reporterName,
            String description,
            double latitude,
            double longitude,
            byte[] photoData,
            String photoContentType) {
        this.reporterEmail = reporterEmail;
        this.reporterName = reporterName;
        this.description = description;
        this.latitude = latitude;
        this.longitude = longitude;
        this.photoData = photoData;
        this.photoContentType = photoContentType;
    }

    public IncidentReport(
            String reporterEmail, String reporterName, String description, double latitude, double longitude,
            byte[] photoData, String photoContentType, IncidentType incidentType, IncidentUrgency urgency) {
        this(reporterEmail, reporterName, description, latitude, longitude, photoData, photoContentType);
        this.incidentType = incidentType;
        this.urgency = urgency;
    }

    public IncidentReport(
            String reporterEmail, String reporterName, String description, double latitude, double longitude,
            byte[] photoData, String photoContentType, IncidentType incidentType, IncidentUrgency urgency,
            String reportedSpecies) {
        this(reporterEmail, reporterName, description, latitude, longitude,
                photoData, photoContentType, incidentType, urgency);
        this.reportedSpecies = reportedSpecies;
    }

    @PrePersist
    void setCreatedAt() {
        createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getReferenceNumber() {
        return id == null ? null : String.format(Locale.ROOT, "%06d", id);
    }

    public String getReporterEmail() {
        return reporterEmail;
    }

    public String getReporterName() {
        return reporterName;
    }

    public String getDescription() {
        return description;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public byte[] getPhotoData() {
        return photoData;
    }

    public String getPhotoContentType() {
        return photoContentType;
    }

    public IncidentType getIncidentType() {
        return incidentType == null ? IncidentType.STRAY_SIGHTING : incidentType;
    }

    public IncidentUrgency getUrgency() {
        return urgency == null ? IncidentUrgency.MEDIUM : urgency;
    }

    public String getReportedSpecies() {
        return reportedSpecies;
    }

    public List<IncidentStatusEvent> getStatusHistory() {
        return statusHistory;
    }

    public IncidentStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getDispatchedAt() {
        return dispatchedAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public void updateStatus(IncidentStatus status) {
        this.status = status;
        if (status == IncidentStatus.DISPATCHED && dispatchedAt == null) {
            dispatchedAt = Instant.now();
        }
        if (status == IncidentStatus.RESOLVED) {
            resolvedAt = Instant.now();
        }
    }
}
