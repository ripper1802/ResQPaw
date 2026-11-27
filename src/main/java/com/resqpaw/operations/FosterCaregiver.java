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
@Table(name = "foster_caregivers")
public class FosterCaregiver {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "organization_email", nullable = false, length = 254)
    private String organizationEmail;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "contact_email", nullable = false, length = 254)
    private String contactEmail;

    @Column(nullable = false, length = 160)
    private String location;

    @Column(nullable = false)
    private int capacity;

    @Column(nullable = false)
    private boolean verified;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected FosterCaregiver() {
    }

    public FosterCaregiver(
            String organizationEmail, String name, String contactEmail, String location, int capacity) {
        this.organizationEmail = organizationEmail;
        this.name = name;
        this.contactEmail = contactEmail;
        this.location = location;
        this.capacity = capacity;
    }

    @PrePersist
    void setCreatedAt() {
        createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getOrganizationEmail() { return organizationEmail; }
    public String getName() { return name; }
    public String getContactEmail() { return contactEmail; }
    public String getLocation() { return location; }
    public int getCapacity() { return capacity; }
    public boolean isVerified() { return verified; }
    public Instant getCreatedAt() { return createdAt; }

    public void setVerified(boolean verified) {
        this.verified = verified;
    }
}
