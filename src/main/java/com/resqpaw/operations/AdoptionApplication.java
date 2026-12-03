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
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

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

    @Column(name = "household_details", length = 1000)
    private String householdDetails;

    @Column(name = "pet_experience", length = 1000)
    private String petExperience;

    @Column(name = "meet_greet_at")
    private LocalDateTime meetGreetAt;

    @Column(name = "meet_greet_format", length = 16)
    private String meetGreetFormat;

    @Column(name = "placement_agreement_reference", length = 120)
    private String placementAgreementReference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private AdoptionStatus status = AdoptionStatus.SUBMITTED;

    @Enumerated(EnumType.STRING)
    @Column(name = "application_stage", length = 32)
    private AdoptionStage stage = AdoptionStage.SUBMITTED;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<AdoptionStatusEvent> statusHistory = new ArrayList<>();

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

    public AdoptionApplication(
            String applicantEmail, String animalName, Long animalId, AdoptionType type,
            String compatibilityNotes, String householdDetails, String petExperience,
            LocalDateTime meetGreetAt, String meetGreetFormat) {
        this(applicantEmail, animalName, animalId, type, compatibilityNotes);
        this.householdDetails = householdDetails;
        this.petExperience = petExperience;
        this.meetGreetAt = meetGreetAt;
        this.meetGreetFormat = meetGreetFormat;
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

    public String getHouseholdDetails() { return householdDetails; }
    public String getPetExperience() { return petExperience; }
    public LocalDateTime getMeetGreetAt() { return meetGreetAt; }
    public String getMeetGreetFormat() { return meetGreetFormat; }
    public String getPlacementAgreementReference() { return placementAgreementReference; }
    public List<AdoptionStatusEvent> getStatusHistory() { return statusHistory; }

    public AdoptionStatus getStatus() {
        return status;
    }

    public AdoptionStage getStage() {
        if (stage != null) {
            return stage;
        }
        return AdoptionStage.valueOf(status.name());
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void updateStatus(AdoptionStatus status) {
        this.status = status;
        this.stage = AdoptionStage.valueOf(status.name());
    }

    public void updateStage(AdoptionStage stage) {
        updateStage(stage, null);
    }

    public void updateStage(AdoptionStage stage, String placementAgreementReference) {
        this.stage = stage;
        this.status = switch (stage) {
            case SUBMITTED -> AdoptionStatus.SUBMITTED;
            case IN_REVIEW, MEET_AND_GREET_SCHEDULED -> AdoptionStatus.IN_REVIEW;
            case APPROVED -> AdoptionStatus.APPROVED;
            case DECLINED -> AdoptionStatus.DECLINED;
        };
        if (stage == AdoptionStage.APPROVED) {
            this.placementAgreementReference = placementAgreementReference;
        }
    }

    public void scheduleMeetAndGreet(LocalDateTime meetGreetAt, String meetGreetFormat) {
        this.meetGreetAt = meetGreetAt;
        this.meetGreetFormat = meetGreetFormat;
    }
}
