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
@Table(name = "responder_queue")
public class ResponderQueueEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "responder_email", nullable = false, unique = true, length = 254)
    private String responderEmail;

    @Column(name = "responder_name", nullable = false, length = 80)
    private String responderName;

    @Column(name = "queue_position", nullable = false)
    private long queuePosition;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ResponderQueueEntry() {
    }

    public ResponderQueueEntry(String responderEmail, String responderName, long queuePosition) {
        this.responderEmail = responderEmail;
        this.responderName = responderName;
        this.queuePosition = queuePosition;
    }

    @PrePersist
    void setCreatedAt() {
        createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getResponderEmail() {
        return responderEmail;
    }

    public String getResponderName() {
        return responderName;
    }

    public long getQueuePosition() {
        return queuePosition;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void moveToPosition(long position) {
        queuePosition = position;
    }
}
