package com.laptophub.laptophub_backend.security.service;

import com.laptophub.laptophub_backend.auth.enums.Role;

import com.laptophub.laptophub_backend.enums.ErrorCode;

import com.laptophub.laptophub_backend.exception.UnauthorizedException;

import com.laptophub.laptophub_backend.security.principal.AuthenticatedUser;

import org.springframework.security.core.Authentication;

import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
public class CurrentUserService {

    // ================================================
    // GET CURRENT AUTHENTICATED USER
    // ================================================

    public AuthenticatedUser getCurrentUser() {

        return findCurrentUser()
                .orElseThrow(this::invalidSession);
    }

    // ================================================
    // FIND CURRENT AUTHENTICATED USER
    // ================================================

    public Optional<AuthenticatedUser> findCurrentUser() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()) {

            return Optional.empty();
        }

        if (!(authentication.getPrincipal()
                instanceof Jwt jwt)) {

            return Optional.empty();
        }

        try {

            String subject = jwt.getSubject();

            String sessionClaim =
                    jwt.getClaimAsString("sid");

            String roleClaim =
                    jwt.getClaimAsString("role");

            String tokenType =
                    jwt.getClaimAsString("token_type");

            Object versionClaim =
                    jwt.getClaims()
                            .get("credential_version");

            if (subject == null
                    || sessionClaim == null
                    || roleClaim == null
                    || !"access".equals(tokenType)) {

                throw invalidSession();
            }

            if (!(versionClaim instanceof Integer)
                    && !(versionClaim instanceof Long)) {

                throw invalidSession();
            }

            long credentialVersion =
                    ((Number) versionClaim)
                            .longValue();

            if (credentialVersion < 0) {

                throw invalidSession();
            }

            UUID accountId =
                    UUID.fromString(subject);

            UUID sessionId =
                    UUID.fromString(sessionClaim);

            Role role =
                    Role.valueOf(roleClaim);

            return Optional.of(

                    new AuthenticatedUser(

                            accountId,

                            sessionId,

                            role,

                            credentialVersion
                    )
            );

        } catch (IllegalArgumentException
                 | ClassCastException exception) {

            throw invalidSession();
        }
    }

    // ================================================
    // ACCOUNT ID
    // ================================================

    public UUID getAccountId() {

        return getCurrentUser().accountId();
    }

    // ================================================
    // SESSION ID
    // ================================================

    public UUID getSessionId() {

        return getCurrentUser().sessionId();
    }

    // ================================================
    // USER ROLE
    // ================================================

    public Role getRole() {

        return getCurrentUser().role();
    }

    // ================================================
    // CREDENTIAL VERSION
    // ================================================

    public long getCredentialVersion() {

        return getCurrentUser()
                .credentialVersion();
    }

    // ================================================
    // ROLE HELPERS
    // ================================================

    public boolean isAdmin() {

        return getCurrentUser().isAdmin();
    }

    public boolean isCustomer() {

        return getCurrentUser().isCustomer();
    }

    public boolean isDeliveryStaff() {

        return getCurrentUser()
                .isDeliveryStaff();
    }

    // ================================================
    // AUTHENTICATION STATUS
    // ================================================

    public boolean isAuthenticated() {

        return findCurrentUser().isPresent();
    }

    // ================================================
    // EXCEPTION HELPER
    // ================================================

    private UnauthorizedException invalidSession() {

        return new UnauthorizedException(

                ErrorCode.INVALID_SESSION,

                "Authentication session is invalid"
        );
    }
}