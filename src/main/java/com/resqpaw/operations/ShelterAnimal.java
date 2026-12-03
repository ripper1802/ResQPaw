package com.resqpaw.operations;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "shelter_animals")
public class ShelterAnimal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(nullable = false, length = 50)
    private String species;

    @Column(length = 80)
    private String breed;

    @Column(name = "age_group", length = 24)
    private String ageGroup;

    @Column(name = "animal_size", length = 24)
    private String size;

    @Column(nullable = false, length = 254)
    private String intakeSource;

    @Column(name = "intake_date", nullable = false)
    private LocalDate intakeDate;

    @Column(name = "quarantine_until")
    private LocalDate quarantineUntil;

    @Column(name = "vaccination_history", nullable = false, length = 2000)
    private String vaccinationHistory;

    @Column(name = "microchip_id", length = 64)
    private String microchipId;

    @Column(name = "intake_notes", length = 2000)
    private String intakeNotes;

    @Column(name = "legal_hold_until")
    private LocalDate legalHoldUntil;

    @Column(name = "current_location", length = 120)
    private String currentLocation;

    @Column(name = "assigned_caregiver", length = 100)
    private String assignedCaregiver;

    @Column(name = "intake_photo_data")
    private byte[] intakePhotoData;

    @Column(name = "intake_photo_content_type", length = 100)
    private String intakePhotoContentType;

    @Column(name = "compatibility_tag_codes", nullable = false, length = 250)
    private String compatibilityTagCodes = "";

    @Column(nullable = false)
    private boolean available;

    @Column(nullable = false, length = 16)
    private ShelterStatus status = ShelterStatus.IN_CARE;

    @Column(name = "shelter_account_id")
    private Long shelterAccountId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ShelterAnimal() {
    }

    public ShelterAnimal(
            String name,
            String species,
            String intakeSource,
            LocalDate intakeDate,
            LocalDate quarantineUntil,
            String vaccinationHistory,
            List<AnimalCompatibility> compatibilityTags,
            boolean available) {
        this.name = name;
        this.species = species;
        this.intakeSource = intakeSource;
        this.intakeDate = intakeDate;
        this.quarantineUntil = quarantineUntil;
        this.vaccinationHistory = vaccinationHistory;
        this.compatibilityTagCodes = compatibilityTags.stream()
                .map(Enum::name)
                .reduce((left, right) -> left + "," + right)
                .orElse("");
        this.available = available;
    }

    @PrePersist
    void setCreatedAt() {
        createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getSpecies() {
        return species;
    }

    public String getBreed() { return breed; }
    public String getAgeGroup() { return ageGroup; }
    public String getSize() { return size; }

    public String getIntakeSource() {
        return intakeSource;
    }

    public LocalDate getIntakeDate() {
        return intakeDate;
    }

    public LocalDate getQuarantineUntil() {
        return quarantineUntil;
    }

    public String getVaccinationHistory() {
        return vaccinationHistory;
    }

    public String getAnimalReference() {
        return "RQP-" + id;
    }

    public String getMicrochipId() {
        return microchipId;
    }

    public String getIntakeNotes() {
        return intakeNotes;
    }

    public LocalDate getLegalHoldUntil() {
        return legalHoldUntil;
    }

    public String getCurrentLocation() {
        return currentLocation;
    }

    public String getAssignedCaregiver() {
        return assignedCaregiver;
    }

    public byte[] getIntakePhotoData() {
        return intakePhotoData;
    }

    public String getIntakePhotoContentType() {
        return intakePhotoContentType;
    }

    public List<AnimalCompatibility> getCompatibilityTags() {
        if (compatibilityTagCodes.isBlank()) {
            return List.of();
        }
        return Arrays.stream(compatibilityTagCodes.split(","))
                .map(AnimalCompatibility::valueOf)
                .toList();
    }

    public boolean matchesAnyCompatibilityTag(Set<AnimalCompatibility> requestedTags) {
        List<AnimalCompatibility> compatibilityTags = getCompatibilityTags();
        return requestedTags.isEmpty()
                || compatibilityTags.isEmpty()
                || compatibilityTags.stream().anyMatch(requestedTags::contains);
    }

    public boolean isAvailable() {
        return available;
    }

    public ShelterStatus getStatus() {
        return status;
    }

    public Long getShelterAccountId() {
        return shelterAccountId;
    }

    public void assignToShelter(Long shelterAccountId) {
        this.shelterAccountId = shelterAccountId;
    }

    public long getLengthOfStayDays() {
        return ChronoUnit.DAYS.between(intakeDate, LocalDate.now());
    }

    public boolean isInQuarantine() {
        return quarantineUntil != null && quarantineUntil.isAfter(LocalDate.now());
    }

    public boolean isOnLegalHold() {
        return legalHoldUntil != null && !legalHoldUntil.isBefore(LocalDate.now());
    }

    public void updateMedicalRecord(LocalDate quarantineUntil, String vaccinationHistory) {
        this.quarantineUntil = quarantineUntil;
        this.vaccinationHistory = vaccinationHistory;
    }

    public void updateIntakeDetails(
            String microchipId,
            String intakeNotes,
            LocalDate legalHoldUntil,
            String currentLocation,
            String assignedCaregiver,
            byte[] intakePhotoData,
            String intakePhotoContentType) {
        this.microchipId = microchipId;
        this.intakeNotes = intakeNotes;
        this.legalHoldUntil = legalHoldUntil;
        this.currentLocation = currentLocation;
        this.assignedCaregiver = assignedCaregiver;
        this.intakePhotoData = intakePhotoData;
        this.intakePhotoContentType = intakePhotoContentType;
    }

    public void updateCareAssignment(String currentLocation, String assignedCaregiver) {
        if (currentLocation != null) {
            this.currentLocation = currentLocation;
        }
        if (assignedCaregiver != null) {
            this.assignedCaregiver = assignedCaregiver;
        }
    }

    public void updateLegalHoldUntil(LocalDate legalHoldUntil) {
        this.legalHoldUntil = legalHoldUntil;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public void updateAdoptionDetails(String breed, String ageGroup, String size) {
        this.breed = breed;
        this.ageGroup = ageGroup;
        this.size = size;
    }

    public void updateStatus(ShelterStatus status) {
        this.status = status;
        if (status != ShelterStatus.IN_CARE) {
            this.available = false;
        }
    }
}
