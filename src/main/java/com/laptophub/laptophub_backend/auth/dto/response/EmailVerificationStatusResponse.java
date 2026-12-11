package com.laptophub.laptophub_backend.auth.dto.response;

import com.laptophub.laptophub_backend.auth.entity.UserAccount;

import java.time.Instant;

public record EmailVerificationStatusResponse(

        String email,

        boolean emailVerified,

        Instant emailVerifiedAt

) {

    public static EmailVerificationStatusResponse from(
            UserAccount account
    ) {

        return new EmailVerificationStatusResponse(

                account.getEmail(),

                account.isEmailVerified(),

                account.getEmailVerifiedAt()
        );
    }
}