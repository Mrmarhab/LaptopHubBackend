package com.laptophub.laptophub_backend.auth.listener;

import com.laptophub.laptophub_backend.auth.event.PasswordResetEvent;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
public class PasswordResetEventListener {

    private final JavaMailSender mailSender;

    private final String from;

    private final String resetUrl;

    public PasswordResetEventListener(
            JavaMailSender mailSender,

            @Value("${app.mail.from}")
            String from,

            @Value("${app.mail.password-reset-url}")
            String resetUrl
    ) {

        this.mailSender = mailSender;
        this.from = from;
        this.resetUrl = resetUrl;
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handle(PasswordResetEvent event) {

        String link =
                resetUrl + "?token=" + event.token();

        SimpleMailMessage message =
                new SimpleMailMessage();

        message.setFrom(from);

        message.setTo(event.email());

        message.setSubject(
                "LaptopHub - Password Reset"
        );

        message.setText(
                "Reset your password using this link:\n\n"
                        + link
                        + "\n\nExpires at: "
                        + event.expiresAt()
                        + "\n\nIgnore this email if you did not request it."
        );

        try {

            mailSender.send(message);

        } catch (MailException exception) {

            log.warn(
                    "Password reset email delivery failed"
            );
        }
    }
}