package com.laptophub.laptophub_backend.auth.service;

import com.laptophub.laptophub_backend.auth.event.EmailVerificationEvent;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import org.springframework.web.util.UriComponentsBuilder;

@Slf4j
@Service
public class VerificationEmailSender {

    private final JavaMailSender mailSender;

    private final String fromAddress;

    private final String verificationUrl;

    public VerificationEmailSender(

            JavaMailSender mailSender,

            @Value("${app.mail.from}")
            String fromAddress,

            @Value("${app.mail.verification-url}")
            String verificationUrl

    ) {

        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
        this.verificationUrl = verificationUrl;
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void sendVerificationEmail(
            EmailVerificationEvent event
    ) {

        String verificationLink =
                UriComponentsBuilder
                        .fromUriString(verificationUrl)
                        .fragment("token=" + event.token())
                        .build()
                        .toUriString();

        SimpleMailMessage message =
                new SimpleMailMessage();

        message.setFrom(fromAddress);

        message.setTo(event.email());

        message.setSubject(
                "Verify your LaptopHub email address"
        );

        message.setText("""
                Welcome to LaptopHub!

                Please verify your email address by
                opening the following link:

                %s

                This verification link expires at:
                %s (UTC)

                If you did not request this email,
                you can safely ignore it.

                Never share your verification link.

                Thank you,
                LaptopHub Team
                """.formatted(
                verificationLink,
                event.expiresAt()
        ));

        try {

            mailSender.send(message);

            log.info(
                    "Verification email submitted to SMTP"
            );

        } catch (MailException exception) {

            // Do not log message bodies, tokens,
            // recipients or SMTP credentials.

            log.warn(
                    "Verification email delivery attempt failed"
            );
        }
    }
}