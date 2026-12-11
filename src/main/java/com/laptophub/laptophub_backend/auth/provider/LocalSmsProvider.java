package com.laptophub.laptophub_backend.auth.provider;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import org.springframework.stereotype.Component;

import java.util.Properties;

@Component
@ConditionalOnProperty(
        name = "app.sms.local-enabled",
        havingValue = "true"
)
public class LocalSmsProvider implements SmsProvider {

    private final JavaMailSender mailSender;

    public LocalSmsProvider() {

        this(createLocalMailSender());
    }

    LocalSmsProvider(JavaMailSender mailSender) {

        this.mailSender = mailSender;
    }

    private static JavaMailSender createLocalMailSender() {

        JavaMailSenderImpl sender =
                new JavaMailSenderImpl();

        sender.setHost("127.0.0.1");

        sender.setPort(1025);

        sender.setDefaultEncoding("UTF-8");

        Properties properties =
                sender.getJavaMailProperties();

        properties.setProperty(
                "mail.smtp.auth",
                "false"
        );

        properties.setProperty(
                "mail.smtp.starttls.enable",
                "false"
        );

        properties.setProperty(
                "mail.smtp.connectiontimeout",
                "5000"
        );

        properties.setProperty(
                "mail.smtp.timeout",
                "5000"
        );

        properties.setProperty(
                "mail.smtp.writetimeout",
                "5000"
        );

        return sender;
    }

    @Override
    public void sendOtp(
            String phoneNumber,
            String otp
    ) {

        SimpleMailMessage message =
                new SimpleMailMessage();

        message.setFrom(
                "sms-simulator@laptophub.test"
        );

        message.setTo(
                "sms-test@laptophub.test"
        );

        message.setSubject(
                "LaptopHub - Local SMS Verification"
        );

        message.setText(
                "LOCAL DEVELOPMENT SMS SIMULATION"
                        + "\n\n"
                        + "Destination phone: "
                        + phoneNumber
                        + "\n\n"
                        + "Your LaptopHub verification code is: "
                        + otp
                        + "\n\n"
                        + "Do not share this code."
                        + "\n\n"
                        + "This message is not a real SMS."
        );

        mailSender.send(message);
    }
}