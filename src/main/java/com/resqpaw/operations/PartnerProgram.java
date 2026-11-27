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

@Entity
@Table(name = "partner_programs")
public class PartnerProgram {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "organization_email", nullable = false, length = 254)
    private String organizationEmail;

    @Column(nullable = false, length = 30)
    private String type;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 2000)
    private String details;

    @Column(name = "scheduled_for")
    private LocalDate scheduledFor;

    @Column(nullable = false, length = 20)
    private String status = "PLANNED";

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected PartnerProgram() {
    }

    public PartnerProgram(String organizationEmail, String type, String title, String details) {
        this(organizationEmail, type, title, details, null);
    }

    public PartnerProgram(
            String organizationEmail, String type, String title, String details, LocalDate scheduledFor) {
        this.organizationEmail = organizationEmail;
        this.type = type;
        this.title = title;
        this.details = details;
        this.scheduledFor = scheduledFor;
    }

    @PrePersist
    void setCreatedAt() {
        createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getOrganizationEmail() {
        return organizationEmail;
    }

    public String getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public String getDetails() {
        return details;
    }

    public LocalDate getScheduledFor() { return scheduledFor; }

    public String getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void updateStatus(String status) {
        this.status = status;
    }
}
