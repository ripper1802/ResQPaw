package com.resqpaw.account;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AccountNameForm {

    @NotBlank(message = "Please enter your name.")
    @Size(max = 80, message = "Your name must be 80 characters or fewer.")
    private String name;

    @NotBlank(message = "Enter your current password to save your name.")
    private String currentPassword;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCurrentPassword() {
        return currentPassword;
    }

    public void setCurrentPassword(String currentPassword) {
        this.currentPassword = currentPassword;
    }
}
