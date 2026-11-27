package com.resqpaw.account;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class AccountRegistrationForm {

    @NotBlank(message = "Please enter your name.")
    @Size(max = 80, message = "Your name must be 80 characters or fewer.")
    private String name;

    @NotBlank(message = "Please enter your email address.")
    @Email(message = "Enter a valid email address.")
    @Size(max = 254, message = "Your email address is too long.")
    private String email;

    @NotBlank(message = "Please choose a password.")
    @Size(min = 8, max = 72, message = "Your password must be between 8 and 72 characters.")
    private String password;

    @Pattern(regexp = "|DOG|CAT|ANY", message = "Choose a valid species preference.")
    private String preferredSpecies;

    @Pattern(regexp = "|PUPPY_KITTEN|YOUNG|ADULT|SENIOR|ANY", message = "Choose a valid age preference.")
    private String preferredAgeGroup;

    @Pattern(regexp = "|SMALL|MEDIUM|LARGE|ANY", message = "Choose a valid size preference.")
    private String preferredSize;

    @Size(max = 80, message = "Your preferred breed must be 80 characters or fewer.")
    private String preferredBreed;

    @Pattern(regexp = "|GOOD_WITH_CHILDREN|GOOD_WITH_DOGS|GOOD_WITH_CATS|ACTIVE_HOME|QUIET_HOME|FIRST_TIME_OWNERS",
            message = "Choose a valid temperament preference.")
    private String preferredTemperament;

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

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getPreferredSpecies() { return preferredSpecies; }
    public void setPreferredSpecies(String preferredSpecies) { this.preferredSpecies = preferredSpecies; }
    public String getPreferredAgeGroup() { return preferredAgeGroup; }
    public void setPreferredAgeGroup(String preferredAgeGroup) { this.preferredAgeGroup = preferredAgeGroup; }
    public String getPreferredSize() { return preferredSize; }
    public void setPreferredSize(String preferredSize) { this.preferredSize = preferredSize; }
    public String getPreferredBreed() { return preferredBreed; }
    public void setPreferredBreed(String preferredBreed) { this.preferredBreed = preferredBreed; }
    public String getPreferredTemperament() { return preferredTemperament; }
    public void setPreferredTemperament(String preferredTemperament) { this.preferredTemperament = preferredTemperament; }
}
