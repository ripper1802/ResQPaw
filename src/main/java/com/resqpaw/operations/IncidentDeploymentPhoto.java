package com.resqpaw.operations;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "incident_deployment_photos")
public class IncidentDeploymentPhoto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "deployment_id", nullable = false)
    private IncidentDeployment deployment;

    @Column(name = "photo_data", nullable = false)
    private byte[] photoData;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    protected IncidentDeploymentPhoto() {
    }

    IncidentDeploymentPhoto(IncidentDeployment deployment, byte[] photoData, String contentType) {
        this.deployment = deployment;
        this.photoData = photoData;
        this.contentType = contentType;
    }

    public Long getId() {
        return id;
    }

    public byte[] getPhotoData() {
        return photoData;
    }

    public String getContentType() {
        return contentType;
    }
}
