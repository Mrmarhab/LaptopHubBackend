package com.laptophub.laptophub_backend.auth.entity;

import com.laptophub.laptophub_backend.auth.enums.Role;
import com.laptophub.laptophub_backend.entity.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.Getter;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Getter
@Entity
@Table(name = "user_accounts", schema = "laptophub")
public class UserAccount extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(
            name = "email",
            nullable = false,
            unique = true,
            length = 254
    )
    private String email;

    @Column(
            name = "password_hash",
            nullable = false,
            length = 255
    )
    private String passwordHash;

    @Column(name = "phone_number", length = 12)
    private String phoneNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 30)
    private Role role;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "email_verified_at")
    private Instant emailVerifiedAt;

    @Column(name = "phone_verified_at")
    private Instant phoneVerifiedAt;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    @Column(name = "credential_version", nullable = false)
    private long credentialVersion = 0;

    protected UserAccount() {
    }

    private UserAccount(
            String email,
            String passwordHash,
            Role role
    ) {

        this.email = Objects.requireNonNull(email)
                .strip()
                .toLowerCase(Locale.ROOT);

        this.passwordHash =
                Objects.requireNonNull(passwordHash);

        this.role = Objects.requireNonNull(role);

        this.enabled = true;
    }
    public void changeVerifiedEmail(
            String value,
            Instant now
    ) {

        if (!enabled) {
            throw new IllegalStateException(
                    "Account disabled"
            );
        }

        String normalized = Objects.requireNonNull(value)
                .strip()
                .toLowerCase(Locale.ROOT);

        if (normalized.isBlank()
                || normalized.length() > 254
                || normalized.equals(email)) {

            throw new IllegalArgumentException(
                    "Invalid email change"
            );
        }

        this.email = normalized;

        this.emailVerifiedAt =
                Objects.requireNonNull(now);

        invalidateCredentials();
    }

    public static UserAccount createDeliveryStaff(
            String email,
            String passwordHash,
            String phoneNumber
    ) {

        UserAccount account = new UserAccount(
                email,
                passwordHash,
                Role.DELIVERY_STAFF
        );

        account.phoneNumber =
                Objects.requireNonNull(phoneNumber);

        return account;
    }
    public void changeVerifiedPhone(
            String value,
            Instant now
    ) {

        if (!enabled) {
            throw new IllegalStateException(
                    "Account disabled"
            );
        }

        if (value == null
                || !value.matches("\\+947[0-9]{8}")
                || value.equals(phoneNumber)) {

            throw new IllegalArgumentException(
                    "Invalid phone change"
            );
        }

        this.phoneNumber = value;

        this.phoneVerifiedAt =
                Objects.requireNonNull(now);

        invalidateCredentials();
    }
    // Existing factory method

    public static UserAccount createCustomer(
            String email,
            String passwordHash
    ) {

        return new UserAccount(
                email,
                passwordHash,
                Role.CUSTOMER
        );
    }

    // Customer registration factory method

    public static UserAccount createCustomer(
            String email,
            String passwordHash,
            String phoneNumber
    ) {

        UserAccount account = new UserAccount(
                email,
                passwordHash,
                Role.CUSTOMER
        );

        account.phoneNumber =
                Objects.requireNonNull(phoneNumber);

        return account;
    }

    public boolean isEmailVerified() {
        return emailVerifiedAt != null;
    }
    public void invalidateCredentials() {

        this.credentialVersion++;
    }
    public void markEmailVerified(Instant now) {

        if (!this.enabled) {

            throw new IllegalStateException(
                    "Cannot verify email for disabled account"
            );
        }

        if (this.emailVerifiedAt == null) {

            this.emailVerifiedAt =
                    Objects.requireNonNull(now);
        }
    }

    public void verifyEmail(Instant verifiedAt) {

        if (!enabled) {

            throw new IllegalStateException(
                    "Cannot verify email for disabled account"
            );
        }

        Objects.requireNonNull(verifiedAt);

        if (emailVerifiedAt == null) {

            this.emailVerifiedAt = verifiedAt;
        }
    }
    public void changePassword(String newPasswordHash) {

        Objects.requireNonNull(newPasswordHash);

        if (newPasswordHash.isBlank()) {

            throw new IllegalArgumentException(
                    "Password hash cannot be blank"
            );
        }

        if (!enabled) {

            throw new IllegalStateException(
                    "Account is disabled"
            );
        }

        this.passwordHash = newPasswordHash;

        invalidateCredentials();
    }
    public void markPhoneVerified(Instant now) {

        if (!this.enabled) {

            throw new IllegalStateException(
                    "Cannot verify phone for disabled account"
            );
        }

        if (this.phoneNumber == null
                || this.phoneNumber.isBlank()) {

            throw new IllegalStateException(
                    "Account does not have a phone number"
            );
        }

        if (this.phoneVerifiedAt == null) {

            this.phoneVerifiedAt =
                    Objects.requireNonNull(now);
        }
    }
    public boolean isPhoneVerified() {
        return phoneVerifiedAt != null;
    }
    public void recordSuccessfulLogin() {

        if (!enabled) {

            throw new IllegalStateException(
                    "Cannot record login for disabled account"
            );
        }

        this.lastLoginAt = Instant.now();
    }
    public void disable() {

        if (enabled) {
            this.enabled = false;
            this.credentialVersion++;
        }
    }

    public void enable() {
        this.enabled = true;
    }
}