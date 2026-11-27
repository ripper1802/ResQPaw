package com.resqpaw.account;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "account_profile_pictures")
public class AccountProfilePicture {

    @Id
    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Column(name = "image_data", nullable = false, columnDefinition = "blob")
    private byte[] imageData;

    @Column(name = "content_type", nullable = false, length = 32)
    private String contentType;

    protected AccountProfilePicture() {
    }

    public AccountProfilePicture(Long accountId, byte[] imageData, String contentType) {
        this.accountId = accountId;
        this.imageData = imageData;
        this.contentType = contentType;
    }

    public Long getAccountId() {
        return accountId;
    }

    public byte[] getImageData() {
        return imageData;
    }

    public String getContentType() {
        return contentType;
    }
}
