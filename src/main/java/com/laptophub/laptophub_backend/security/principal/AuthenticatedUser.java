package com.laptophub.laptophub_backend.security.principal;

import com.laptophub.laptophub_backend.auth.enums.Role;

import java.util.Objects;
import java.util.UUID;

public record AuthenticatedUser(

        UUID accountId,

        UUID sessionId,

        Role role,

        long credentialVersion

) {

    public AuthenticatedUser {

        Objects.requireNonNull(accountId);

        Objects.requireNonNull(sessionId);

        Objects.requireNonNull(role);

        if (credentialVersion < 0) {

            throw new IllegalArgumentException(
                    "Credential version cannot be negative"
            );
        }
    }

    public boolean isAdmin() {

        return role == Role.ADMIN;
    }

    public boolean isCustomer() {

        return role == Role.CUSTOMER;
    }

    public boolean isDeliveryStaff() {

        return role == Role.DELIVERY_STAFF;
    }
}