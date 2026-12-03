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
@Table(name = "shelter_care_logs")
public class ShelterCareLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "animal_id", nullable = false)
    private ShelterAnimal animal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private ShelterCareType type;

    @Column(nullable = false, length = 2000)
    private String notes;

    @Column(name = "location_snapshot", length = 120)
    private String locationSnapshot;

    @Column(name = "recorded_by", nullable = false, length = 254)
    private String recordedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ShelterCareLog() {
    }

    public ShelterCareLog(
            ShelterAnimal animal,
            ShelterCareType type,
            String notes,
            String locationSnapshot,
            String recordedBy) {
        this.animal = animal;
        this.type = type;
        this.notes = notes;
        this.locationSnapshot = locationSnapshot;
        this.recordedBy = recordedBy;
    }

    @PrePersist
    void setCreatedAt() {
        createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public ShelterCareType getType() {
        return type;
    }

    public Long getAnimalId() {
        return animal.getId();
    }

    public String getNotes() {
        return notes;
    }

    public String getLocationSnapshot() {
        return locationSnapshot;
    }

    public String getRecordedBy() {
        return recordedBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
