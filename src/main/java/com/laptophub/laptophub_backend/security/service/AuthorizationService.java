package com.laptophub.laptophub_backend.security.service;

import com.laptophub.laptophub_backend.auth.enums.Role;

import com.laptophub.laptophub_backend.exception.ForbiddenException;

import com.laptophub.laptophub_backend.security.principal.AuthenticatedUser;

import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Objects;

@Service
public class AuthorizationService {

    private final CurrentUserService
            currentUserService;

    public AuthorizationService(
            CurrentUserService currentUserService
    ) {

        this.currentUserService =
                currentUserService;
    }

    // ================================================
    // REQUIRE SPECIFIC ROLE
    // ================================================

    public void requireRole(Role requiredRole) {

        Objects.requireNonNull(requiredRole);

        AuthenticatedUser currentUser =
                currentUserService.getCurrentUser();

        if (currentUser.role() != requiredRole) {

            throw accessDenied();
        }
    }

    // ================================================
    // REQUIRE ANY ALLOWED ROLE
    // ================================================

    public void requireAnyRole(Role... allowedRoles) {

        if (allowedRoles == null
                || allowedRoles.length == 0
                || Arrays.stream(allowedRoles)
                .anyMatch(Objects::isNull)) {

            throw new IllegalArgumentException(
                    "Allowed roles must be specified"
            );
        }

        Role currentRole =
                currentUserService.getRole();

        boolean authorized =
                Arrays.stream(allowedRoles)
                        .anyMatch(role ->
                                role == currentRole
                        );

        if (!authorized) {

            throw accessDenied();
        }
    }

    // ================================================
    // ADMIN AUTHORIZATION
    // ================================================

    public void requireAdmin() {

        requireRole(Role.ADMIN);
    }

    // ================================================
    // CUSTOMER AUTHORIZATION
    // ================================================

    public void requireCustomer() {

        requireRole(Role.CUSTOMER);
    }

    // ================================================
    // DELIVERY STAFF AUTHORIZATION
    // ================================================

    public void requireDeliveryStaff() {

        requireRole(Role.DELIVERY_STAFF);
    }

    // ================================================
    // EXCEPTION HELPER
    // ================================================

    private ForbiddenException accessDenied() {

        return new ForbiddenException(
                "You do not have permission to perform this operation"
        );
    }
}