package com.resqpaw.operations;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "adoption_status_events")
public class AdoptionStatusEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    private AdoptionApplication application;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private AdoptionStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private AdoptionStage stage;

    @Column(name = "changed_at", nullable = false)
    private Instant changedAt;

    protected AdoptionStatusEvent() {
    }

    public AdoptionStatusEvent(AdoptionApplication application, AdoptionStage stage) {
        this.application = application;
        this.stage = stage;
        this.status = switch (stage) {
            case SUBMITTED -> AdoptionStatus.SUBMITTED;
            case IN_REVIEW, MEET_AND_GREET_SCHEDULED -> AdoptionStatus.IN_REVIEW;
            case APPROVED -> AdoptionStatus.APPROVED;
            case DECLINED -> AdoptionStatus.DECLINED;
        };
        this.changedAt = Instant.now();
    }

    public AdoptionStage getStage() {
        return stage == null ? AdoptionStage.valueOf(status.name()) : stage;
    }
    public Instant getChangedAt() { return changedAt; }
}
