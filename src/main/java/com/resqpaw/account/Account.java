package com.resqpaw.account;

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
@Table(name = "accounts")
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 60)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "varchar(20) not null default 'USER'")
    private AccountRole role;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false, columnDefinition = "boolean not null default false")
    private boolean archived;

    @Column(name = "preferred_species", length = 50)
    private String preferredSpecies;

    @Column(name = "preferred_age_group", length = 24)
    private String preferredAgeGroup;

    @Column(name = "preferred_size", length = 24)
    private String preferredSize;

    @Column(name = "preferred_breed", length = 80)
    private String preferredBreed;

    @Column(name = "preferred_temperament", length = 32)
    private String preferredTemperament;

    @Column(name = "shelter_capacity")
    private Integer shelterCapacity;

    protected Account() {
    }

    public Account(String name, String email, String passwordHash, AccountRole role) {
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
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

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public AccountRole getRole() {
        return role;
    }

    public Integer getShelterCapacity() {
        return shelterCapacity;
    }

    public void updateShelterCapacity(int shelterCapacity) {
        this.shelterCapacity = shelterCapacity;
    }

    public void updateRole(AccountRole role) {
        this.role = role;
    }

    public void updateProfile(String name, String email) {
        this.name = name;
        this.email = email;
    }

    public void updateName(String name) {
        this.name = name;
    }

    public void updatePassword(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public boolean isArchived() {
        return archived;
    }

    public String getPreferredSpecies() { return preferredSpecies; }
    public String getPreferredAgeGroup() { return preferredAgeGroup; }
    public String getPreferredSize() { return preferredSize; }
    public String getPreferredBreed() { return preferredBreed; }
    public String getPreferredTemperament() { return preferredTemperament; }

    public void updatePetPreferences(
            String species, String ageGroup, String size, String breed, String temperament) {
        preferredSpecies = species;
        preferredAgeGroup = ageGroup;
        preferredSize = size;
        preferredBreed = breed;
        preferredTemperament = temperament;
    }

    public void archive() {
        archived = true;
    }

    public void restore() {
        archived = false;
    }
}
