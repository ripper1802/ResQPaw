package com.resqpaw.operations;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "foster_assignments")
public class FosterAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "caregiver_id", nullable = false)
    private Long caregiverId;

    @Column(name = "animal_id", nullable = false)
    private Long animalId;

    @Column(name = "animal_name", nullable = false, length = 80)
    private String animalName;

    @Column(name = "caregiver_name", nullable = false, length = 100)
    private String caregiverName;

    @Column(nullable = false, length = 16)
    private String status = "ACTIVE";

    @Column(name = "assigned_at", nullable = false, updatable = false)
    private Instant assignedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected FosterAssignment() {
    }

    public FosterAssignment(Long caregiverId, Long animalId, String animalName, String caregiverName) {
        this.caregiverId = caregiverId;
        this.animalId = animalId;
        this.animalName = animalName;
        this.caregiverName = caregiverName;
    }

    @PrePersist
    void setAssignedAt() {
        assignedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getCaregiverId() { return caregiverId; }
    public Long getAnimalId() { return animalId; }
    public String getAnimalName() { return animalName; }
    public String getCaregiverName() { return caregiverName; }
    public String getStatus() { return status; }
    public Instant getAssignedAt() { return assignedAt; }
    public Instant getCompletedAt() { return completedAt; }

    public void complete() {
        status = "COMPLETED";
        completedAt = Instant.now();
    }
}
