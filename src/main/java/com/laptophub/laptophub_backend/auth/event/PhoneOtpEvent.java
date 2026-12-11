package com.laptophub.laptophub_backend.auth.event;

public record PhoneOtpEvent(

        String phoneNumber,

        String otp

) {

    @Override
    public String toString() {

        return "PhoneOtpEvent[REDACTED]";
    }
}