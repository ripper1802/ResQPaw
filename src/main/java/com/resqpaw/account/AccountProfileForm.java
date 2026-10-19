package com.resqpaw.account;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AccountProfileForm {

    @NotBlank(message = "Please enter your name.")
    @Size(max = 80, message = "Your name must be 80 characters or fewer.")
    private String name;

    @NotBlank(message = "Please enter your email address.")
    @Email(message = "Enter a valid email address.")
    @Size(max = 254, message = "Your email address is too long.")
    private String email;

    @NotBlank(message = "Enter your current password to save profile changes.")
    private String currentPassword;

    @Size(max = 72, message = "Your new password must use 72 UTF-8 bytes or fewer.")
    private String newPassword;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getCurrentPassword() {
        return currentPassword;
    }

    public void setCurrentPassword(String currentPassword) {
        this.currentPassword = currentPassword;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }
}
