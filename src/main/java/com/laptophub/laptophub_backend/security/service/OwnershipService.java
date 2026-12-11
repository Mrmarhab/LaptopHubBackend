package com.laptophub.laptophub_backend.security.service;

import com.laptophub.laptophub_backend.exception.ForbiddenException;

import com.laptophub.laptophub_backend.security.principal.AuthenticatedUser;

import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class OwnershipService {

    private final CurrentUserService
            currentUserService;

    public OwnershipService(
            CurrentUserService currentUserService
    ) {

        this.currentUserService =
                currentUserService;
    }

    // ================================================
    // CHECK RESOURCE OWNERSHIP
    // ================================================

    public boolean isOwner(UUID ownerAccountId) {

        UUID currentAccountId =
                currentUserService.getAccountId();

        return ownerAccountId != null
                && ownerAccountId.equals(
                currentAccountId
        );
    }

    // ================================================
    // REQUIRE RESOURCE OWNERSHIP
    // ================================================

    public void requireOwnership(
            UUID ownerAccountId
    ) {

        if (!isOwner(ownerAccountId)) {

            throw accessDenied();
        }
    }

    // ================================================
    // REQUIRE OWNER OR ADMIN
    // ================================================

    public void requireOwnerOrAdmin(
            UUID ownerAccountId
    ) {

        AuthenticatedUser currentUser =
                currentUserService.getCurrentUser();

        if (ownerAccountId == null) {

            throw accessDenied();
        }

        if (currentUser.isAdmin()) {

            return;
        }

        if (!ownerAccountId.equals(
                currentUser.accountId()
        )) {

            throw accessDenied();
        }
    }

    // ================================================
    // REQUIRE ASSIGNED DELIVERY STAFF OR ADMIN
    // ================================================

    public void requireAssignedDeliveryStaffOrAdmin(
            UUID assignedStaffAccountId
    ) {

        AuthenticatedUser currentUser =
                currentUserService.getCurrentUser();

        if (currentUser.isAdmin()) {

            return;
        }

        if (!currentUser.isDeliveryStaff()) {

            throw accessDenied();
        }

        if (assignedStaffAccountId == null
                || !assignedStaffAccountId.equals(
                currentUser.accountId()
        )) {

            throw accessDenied();
        }
    }

    // ================================================
    // EXCEPTION HELPER
    // ================================================

    private ForbiddenException accessDenied() {

        return new ForbiddenException(
                "You do not have permission to access this resource"
        );
    }
}