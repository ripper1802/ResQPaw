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
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "incident_deployments")
public class IncidentDeployment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "incident_id", nullable = false)
    private IncidentReport incident;

    @Column(name = "responder_email", nullable = false, length = 254)
    private String responderEmail;

    @Column(name = "responder_name", nullable = false, length = 80)
    private String responderName;

    @Column(name = "deployed_by", nullable = false, length = 254)
    private String deployedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private IncidentDeploymentStatus status = IncidentDeploymentStatus.AWAITING_RESPONSE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "responded_at")
    private Instant respondedAt;

    @Column(name = "response_note", length = 500)
    private String responseNote;

    @Column(name = "triage_notes", length = 2000)
    private String triageNotes;

    @Column(name = "condition_photo_data")
    private byte[] conditionPhotoData;

    @Column(name = "condition_photo_content_type", length = 100)
    private String conditionPhotoContentType;

    @Column(name = "rescued_animal_species", length = 80)
    private String rescuedAnimalSpecies;

    @Column(name = "rescued_animal_estimated_age", length = 60)
    private String rescuedAnimalEstimatedAge;

    @Column(name = "rescued_animal_sex", length = 30)
    private String rescuedAnimalSex;

    @Column(name = "rescued_animal_markings", length = 250)
    private String rescuedAnimalMarkings;

    @Column(name = "rescued_animal_condition", length = 500)
    private String rescuedAnimalCondition;

    @Column(name = "shelter_destination", length = 160)
    private String shelterDestination;

    @Column(name = "shelter_account_id")
    private Long shelterAccountId;

    @Column(name = "handover_recipient", length = 100)
    private String handoverRecipient;

    @Column(name = "handover_notes", length = 1000)
    private String handoverNotes;

    @Column(name = "handed_over_at")
    private Instant handedOverAt;

    @OneToMany(mappedBy = "deployment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<IncidentMissionReport> missionReports = new ArrayList<>();

    @OneToMany(mappedBy = "deployment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<IncidentDeploymentPhoto> additionalConditionPhotos = new ArrayList<>();

    protected IncidentDeployment() {
    }

    public IncidentDeployment(
            IncidentReport incident, String responderEmail, String responderName, String deployedBy,
            String shelterDestination) {
        this(incident, responderEmail, responderName, deployedBy, shelterDestination, null);
    }

    public IncidentDeployment(
            IncidentReport incident, String responderEmail, String responderName, String deployedBy,
            String shelterDestination, Long shelterAccountId) {
        this.incident = incident;
        this.responderEmail = responderEmail;
        this.responderName = responderName;
        this.deployedBy = deployedBy;
        this.shelterDestination = shelterDestination;
        this.shelterAccountId = shelterAccountId;
    }

    @PrePersist
    void setCreatedAt() {
        createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public IncidentReport getIncident() {
        return incident;
    }

    public String getResponderEmail() {
        return responderEmail;
    }

    public String getResponderName() {
        return responderName;
    }

    public String getDeployedBy() {
        return deployedBy;
    }

    public IncidentDeploymentStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getRespondedAt() {
        return respondedAt;
    }

    public String getResponseNote() {
        return responseNote;
    }

    public String getTriageNotes() {
        return triageNotes;
    }

    public byte[] getConditionPhotoData() {
        return conditionPhotoData;
    }

    public String getConditionPhotoContentType() {
        return conditionPhotoContentType;
    }

    public String getShelterDestination() {
        return shelterDestination;
    }

    public Long getShelterAccountId() {
        return shelterAccountId;
    }

    public void assignShelterDestination(String shelterDestination) {
        this.shelterDestination = shelterDestination;
        this.shelterAccountId = null;
    }

    public void assignShelterDestination(String shelterDestination, Long shelterAccountId) {
        this.shelterDestination = shelterDestination;
        this.shelterAccountId = shelterAccountId;
    }

    public String getHandoverRecipient() {
        return handoverRecipient;
    }

    public String getHandoverNotes() {
        return handoverNotes;
    }

    public Instant getHandedOverAt() {
        return handedOverAt;
    }

    public String getRescuedAnimalSpecies() {
        return rescuedAnimalSpecies;
    }

    public String getRescuedAnimalEstimatedAge() {
        return rescuedAnimalEstimatedAge;
    }

    public String getRescuedAnimalSex() {
        return rescuedAnimalSex;
    }

    public String getRescuedAnimalMarkings() {
        return rescuedAnimalMarkings;
    }

    public String getRescuedAnimalCondition() {
        return rescuedAnimalCondition;
    }

    public List<IncidentMissionReport> getMissionReports() {
        return missionReports;
    }

    public List<IncidentDeploymentPhoto> getAdditionalConditionPhotos() {
        return additionalConditionPhotos;
    }

    public void accept() {
        status = IncidentDeploymentStatus.ACCEPTED;
        respondedAt = Instant.now();
        responseNote = null;
    }

    public void decline(String note) {
        status = IncidentDeploymentStatus.DECLINED;
        respondedAt = Instant.now();
        responseNote = note;
    }

    public void recordTriage(String notes, byte[] photoData, String photoContentType) {
        triageNotes = notes;
        conditionPhotoData = photoData;
        conditionPhotoContentType = photoContentType;
    }

    public void addAdditionalConditionPhoto(byte[] photoData, String contentType) {
        additionalConditionPhotos.add(new IncidentDeploymentPhoto(this, photoData, contentType));
    }

    public void recordRescuedAnimal(
            String species, String estimatedAge, String sex, String markings, String condition) {
        rescuedAnimalSpecies = species;
        rescuedAnimalEstimatedAge = estimatedAge;
        rescuedAnimalSex = sex;
        rescuedAnimalMarkings = markings;
        rescuedAnimalCondition = condition;
    }

    public void addMissionReport(IncidentStatus status, String reportText) {
        missionReports.add(new IncidentMissionReport(this, status, reportText));
    }

    public void completeHandover(String recipient, String notes) {
        handoverRecipient = recipient;
        handoverNotes = notes;
        handedOverAt = Instant.now();
        status = IncidentDeploymentStatus.COMPLETED;
    }
}
