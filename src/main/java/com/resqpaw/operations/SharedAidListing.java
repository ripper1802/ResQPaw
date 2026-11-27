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
@Table(name = "shared_aid_listings")
public class SharedAidListing {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "organization_email", nullable = false, length = 254)
    private String organizationEmail;

    @Column(nullable = false, length = 12)
    private String direction;

    @Column(nullable = false, length = 40)
    private String category;

    @Column(nullable = false, length = 120)
    private String item;

    @Column(nullable = false, length = 80)
    private String quantity;

    @Column(nullable = false, length = 160)
    private String location;

    @Column(nullable = false, length = 1000)
    private String details;

    @Column(nullable = false, length = 16)
    private String status = "OPEN";

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected SharedAidListing() {
    }

    public SharedAidListing(
            String organizationEmail, String direction, String category, String item,
            String quantity, String location, String details) {
        this.organizationEmail = organizationEmail;
        this.direction = direction;
        this.category = category;
        this.item = item;
        this.quantity = quantity;
        this.location = location;
        this.details = details;
    }

    @PrePersist
    void setCreatedAt() {
        createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getOrganizationEmail() { return organizationEmail; }
    public String getDirection() { return direction; }
    public String getCategory() { return category; }
    public String getItem() { return item; }
    public String getQuantity() { return quantity; }
    public String getLocation() { return location; }
    public String getDetails() { return details; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }

    public void updateStatus(String status) {
        this.status = status;
    }
}
