package com.laptophub.laptophub_backend.auth.event;

import com.laptophub.laptophub_backend.auth.provider.SmsProvider;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Component;

import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class PhoneOtpEventListener {

    private static final Logger log =
            LoggerFactory.getLogger(
                    PhoneOtpEventListener.class
            );

    private final SmsProvider smsProvider;

    public PhoneOtpEventListener(
            SmsProvider smsProvider
    ) {

        this.smsProvider = smsProvider;
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handlePhoneOtp(
            PhoneOtpEvent event
    ) {

        try {

            smsProvider.sendOtp(

                    event.phoneNumber(),

                    event.otp()
            );

        } catch (RuntimeException exception) {

            // Never log the OTP, phone number,
            // message body or provider exception content.

            log.error(
                    "Phone verification OTP delivery failed"
            );
        }
    }
}