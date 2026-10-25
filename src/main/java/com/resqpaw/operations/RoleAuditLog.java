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
@Table(name = "role_audit_logs")
public class RoleAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "actor_email", nullable = false, length = 254)
    private String actorEmail;

    @Column(name = "target_email", nullable = false, length = 254)
    private String targetEmail;

    @Column(name = "previous_role", nullable = false, length = 20)
    private String previousRole;

    @Column(name = "new_role", nullable = false, length = 20)
    private String newRole;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected RoleAuditLog() {
    }

    public RoleAuditLog(String actorEmail, String targetEmail, String previousRole, String newRole) {
        this.actorEmail = actorEmail;
        this.targetEmail = targetEmail;
        this.previousRole = previousRole;
        this.newRole = newRole;
    }

    @PrePersist
    void setCreatedAt() {
        createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getActorEmail() {
        return actorEmail;
    }

    public String getTargetEmail() {
        return targetEmail;
    }

    public String getPreviousRole() {
        return previousRole;
    }

    public String getNewRole() {
        return newRole;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
