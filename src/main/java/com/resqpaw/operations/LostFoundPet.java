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
import java.time.LocalDate;

@Entity
@Table(name = "lost_found_pets")
public class LostFoundPet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "owner_email", nullable = false, length = 254)
    private String ownerEmail;

    @Column(name = "public_contact_email", nullable = false, length = 254)
    private String publicContactEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private LostFoundStatus status;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(nullable = false, length = 50)
    private String species;

    @Column(length = 80)
    private String breed;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(name = "last_seen_location", nullable = false, length = 300)
    private String lastSeenLocation;

    @Column(name = "last_seen_date", nullable = false)
    private LocalDate lastSeenDate;

    @Column(name = "latitude")
    private Double latitude;

    @Column(name = "longitude")
    private Double longitude;

    @Column(name = "photo_data")
    private byte[] photoData;

    @Column(name = "photo_content_type", length = 100)
    private String photoContentType;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected LostFoundPet() {
    }

    public LostFoundPet(
            String ownerEmail, String publicContactEmail, LostFoundStatus status, String name, String species, String breed,
            String description, String lastSeenLocation, LocalDate lastSeenDate,
            Double latitude, Double longitude, byte[] photoData, String photoContentType) {
        this.ownerEmail = ownerEmail;
        this.publicContactEmail = publicContactEmail;
        this.status = status;
        this.name = name;
        this.species = species;
        this.breed = breed;
        this.description = description;
        this.lastSeenLocation = lastSeenLocation;
        this.lastSeenDate = lastSeenDate;
        this.latitude = latitude;
        this.longitude = longitude;
        this.photoData = photoData;
        this.photoContentType = photoContentType;
    }

    @PrePersist
    void setCreatedAt() {
        createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getOwnerEmail() { return ownerEmail; }
    public String getPublicContactEmail() { return publicContactEmail; }
    public LostFoundStatus getStatus() { return status; }
    public String getName() { return name; }
    public String getSpecies() { return species; }
    public String getBreed() { return breed; }
    public String getDescription() { return description; }
    public String getLastSeenLocation() { return lastSeenLocation; }
    public LocalDate getLastSeenDate() { return lastSeenDate; }
    public Double getLatitude() { return latitude; }
    public Double getLongitude() { return longitude; }
    public byte[] getPhotoData() { return photoData; }
    public String getPhotoContentType() { return photoContentType; }
    public Instant getCreatedAt() { return createdAt; }

    public void markReunited() {
        status = LostFoundStatus.REUNITED;
    }
}
