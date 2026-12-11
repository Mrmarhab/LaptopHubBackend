package com.laptophub.laptophub_backend.auth.dto.response;

import java.time.Instant;

public record PhoneVerificationStatusResponse(

        String phoneNumber,

        boolean phoneVerified,

        Instant phoneVerifiedAt

) {
}