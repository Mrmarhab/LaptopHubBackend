package com.laptophub.laptophub_backend.auth.provider;

public interface SmsProvider {

    void sendOtp(
            String phoneNumber,
            String otp
    );
}