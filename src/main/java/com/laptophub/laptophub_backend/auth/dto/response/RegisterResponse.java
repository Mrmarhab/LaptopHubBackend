package com.laptophub.laptophub_backend.auth.dto.response;

import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.auth.enums.Role;

import java.time.Instant;
import java.util.UUID;

public record RegisterResponse(

        UUID id,

        String email,

        String phoneNumber,

        Role role,

        boolean emailVerified,

        boolean phoneVerified,

        Instant createdAt

) {

    public static RegisterResponse from(
            UserAccount account
    ) {

        return new RegisterResponse(
                account.getId(),
                account.getEmail(),
                account.getPhoneNumber(),
                account.getRole(),
                account.isEmailVerified(),
                account.isPhoneVerified(),
                account.getCreatedAt()
        );
    }
}