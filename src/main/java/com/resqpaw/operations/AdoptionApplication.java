package com.resqpaw.operations;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "adoption_applications")
public class AdoptionApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "applicant_email", nullable = false, length = 254)
    private String applicantEmail;

    @Column(name = "animal_name", nullable = false, length = 80)
    private String animalName;

    @Column(name = "animal_id", nullable = false)
    private Long animalId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private AdoptionType type;

    @Column(name = "compatibility_notes", nullable = false, length = 2000)
    private String compatibilityNotes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private AdoptionStatus status = AdoptionStatus.SUBMITTED;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected AdoptionApplication() {
    }

    public AdoptionApplication(
            String applicantEmail, String animalName, Long animalId, AdoptionType type, String compatibilityNotes) {
        this.applicantEmail = applicantEmail;
        this.animalName = animalName;
        this.animalId = animalId;
        this.type = type;
        this.compatibilityNotes = compatibilityNotes;
    }

    @PrePersist
    void setCreatedAt() {
        createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getApplicantEmail() {
        return applicantEmail;
    }

    public String getAnimalName() {
        return animalName;
    }

    public Long getAnimalId() {
        return animalId;
    }

    public AdoptionType getType() {
        return type;
    }

    public String getCompatibilityNotes() {
        return compatibilityNotes;
    }

    public AdoptionStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void updateStatus(AdoptionStatus status) {
        this.status = status;
    }
}
