package com.laptophub.laptophub_backend.user.entity;

import com.laptophub.laptophub_backend.entity.BaseEntity;
import com.laptophub.laptophub_backend.user.validation.ProfileNameRules;

import jakarta.persistence.*;

import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "user_profiles", schema = "laptophub")
public class UserProfile extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(
            name = "user_account_id",
            nullable = false,
            unique = true,
            updatable = false
    )
    private UUID userAccountId;

    @Column(
            name = "first_name",
            nullable = false,
            length = 100
    )
    private String firstName;

    @Column(
            name = "last_name",
            nullable = false,
            length = 100
    )
    private String lastName;

    // ======================================================
    // JPA CONSTRUCTOR
    // ======================================================

    protected UserProfile() {
    }

    // ======================================================
    // FACTORY METHOD
    // ======================================================

    public static UserProfile create(
            UUID accountId,
            String firstName,
            String lastName
    ) {

        UserProfile profile = new UserProfile();

        profile.userAccountId = Objects.requireNonNull(
                accountId,
                "User account ID must not be null"
        );

        profile.updateProfile(firstName, lastName);

        return profile;
    }

    // ======================================================
    // UPDATE PROFILE
    // ======================================================

    public void updateProfile(
            String firstName,
            String lastName
    ) {

        // Validate both names before modifying the entity.
        // This prevents partial updates if validation fails.

        String normalizedFirstName =
                ProfileNameRules.normalize(firstName);

        String normalizedLastName =
                ProfileNameRules.normalize(lastName);

        this.firstName = normalizedFirstName;
        this.lastName = normalizedLastName;
    }

    // ======================================================
    // BACKWARD COMPATIBILITY
    // ======================================================

    public void updateNames(
            String firstName,
            String lastName
    ) {

        updateProfile(firstName, lastName);
    }

    // ======================================================
    // FULL NAME
    // ======================================================

    @Transient
    public String getFullName() {

        return firstName + " " + lastName;
    }

    // ======================================================
    // GETTERS
    // ======================================================

    public UUID getId() {
        return id;
    }


    public UUID getUserAccountId() {
        return userAccountId;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }
}