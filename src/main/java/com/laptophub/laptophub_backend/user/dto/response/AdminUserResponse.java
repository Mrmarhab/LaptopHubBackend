package com.laptophub.laptophub_backend.user.dto.response;


import com.laptophub.laptophub_backend.auth.enums.Role;
import java.time.Instant;
import java.util.UUID;

public record AdminUserResponse(UUID id, String email, String phoneNumber, Role role,
        boolean enabled, boolean emailVerified, boolean phoneVerified,
        String firstName, String lastName, boolean profileComplete,
        Instant createdAt, Instant updatedAt, Instant lastLoginAt) {
    @Override public String toString() { return "AdminUserResponse[REDACTED]"; }
}
