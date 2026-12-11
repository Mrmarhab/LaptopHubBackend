package com.laptophub.laptophub_backend.auth.controller;

import com.laptophub.laptophub_backend.auth.dto.request.PhoneVerificationRequest;
import com.laptophub.laptophub_backend.auth.dto.response.PhoneVerificationStatusResponse;
import com.laptophub.laptophub_backend.auth.service.PhoneVerificationService;

import com.laptophub.laptophub_backend.enums.ErrorCode;
import com.laptophub.laptophub_backend.exception.InvalidPhoneOtpException;
import com.laptophub.laptophub_backend.exception.TooManyRequestsException;

import com.laptophub.laptophub_backend.security.config.SecurityConfig;
import com.laptophub.laptophub_backend.security.service.CustomUserDetailsService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;

import org.springframework.context.annotation.Import;

import org.springframework.http.MediaType;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import com.laptophub.laptophub_backend.security.ratelimit.RateLimitService;
import com.laptophub.laptophub_backend.security.audit.SecurityAuditService;

import org.springframework.test.context.bean.override.mockito.MockitoBean;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
        controllers = PhoneVerificationController.class,
        properties = {
                "app.security.swagger-public=false",
                "app.security.rate-limit.enabled=false",
                "spring.jackson.deserialization.fail-on-unknown-properties=true"
        }
)
@Import(SecurityConfig.class)
class PhoneVerificationControllerTest {

    @MockitoBean
    private RateLimitService rateLimitService;

    @MockitoBean
    private SecurityAuditService securityAuditService;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PhoneVerificationService
            phoneVerificationService;

    @MockitoBean
    private CustomUserDetailsService
            customUserDetailsService;

    @MockitoBean
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static final String BASE_URL =
            "/api/v1/auth/phone";

    private static final UUID ACCOUNT_ID =
            UUID.randomUUID();

    private static final UUID SESSION_ID =
            UUID.randomUUID();

    private static final String PHONE_NUMBER =
            "+94771234567";

    // ================================================
    // JWT HELPER
    // ================================================

    private RequestPostProcessor authenticatedUser() {

        return jwt().jwt(builder -> builder

                .subject(ACCOUNT_ID.toString())

                .claim(
                        "sid",
                        SESSION_ID.toString()
                )

                .claim(
                        "role",
                        "CUSTOMER"
                )

                .claim(
                        "credential_version",
                        0L
                )

                .claim(
                        "token_type",
                        "access"
                )
        );
    }

    // ================================================
    // REQUEST OTP TESTS
    // ================================================

    @Test
    void shouldRequestOtpSuccessfully() throws Exception {

        mockMvc.perform(
                        post(BASE_URL + "/request-otp")
                                .with(authenticatedUser())
                )
                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.success")
                                .value(true)
                )

                .andExpect(
                        jsonPath("$.message")
                                .value(
                                        "Phone verification OTP request processed successfully"
                                )
                );

        verify(phoneVerificationService)
                .requestOtp(ACCOUNT_ID);
    }

    @Test
    void shouldRejectOtpRequestWithoutAuthentication()
            throws Exception {

        mockMvc.perform(
                        post(BASE_URL + "/request-otp")
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(
                phoneVerificationService
        );
    }

    @Test
    void shouldReturn429WhenCooldownIsActive()
            throws Exception {

        doThrow(
                new TooManyRequestsException(
                        ErrorCode.PHONE_OTP_COOLDOWN,
                        "Please wait before requesting another OTP"
                )
        ).when(phoneVerificationService)
                .requestOtp(ACCOUNT_ID);

        mockMvc.perform(
                        post(BASE_URL + "/request-otp")
                                .with(authenticatedUser())
                )
                .andExpect(
                        status().isTooManyRequests()
                )

                .andExpect(
                        jsonPath("$.code")
                                .value("PHONE_OTP_COOLDOWN")
                );
    }

    @Test
    void shouldReturn429WhenHourlyLimitIsReached()
            throws Exception {

        doThrow(
                new TooManyRequestsException(
                        ErrorCode.PHONE_OTP_RATE_LIMIT,
                        "Hourly OTP request limit reached"
                )
        ).when(phoneVerificationService)
                .requestOtp(ACCOUNT_ID);

        mockMvc.perform(
                        post(BASE_URL + "/request-otp")
                                .with(authenticatedUser())
                )
                .andExpect(
                        status().isTooManyRequests()
                )

                .andExpect(
                        jsonPath("$.code")
                                .value("PHONE_OTP_RATE_LIMIT")
                );
    }

    // ================================================
    // VERIFY OTP TESTS
    // ================================================

    @Test
    void shouldVerifyOtpSuccessfully() throws Exception {

        mockMvc.perform(
                        post(BASE_URL + "/verify")

                                .with(authenticatedUser())

                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )

                                .content("""
                                        {
                                            "otp": "123456"
                                        }
                                        """)
                )
                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.success")
                                .value(true)
                )

                .andExpect(
                        jsonPath("$.message")
                                .value(
                                        "Phone number verified successfully"
                                )
                );

        verify(phoneVerificationService)
                .verify(
                        eq(ACCOUNT_ID),
                        eq(
                                new PhoneVerificationRequest(
                                        "123456"
                                )
                        )
                );
    }

    @Test
    void shouldRejectVerificationWithoutAuthentication()
            throws Exception {

        mockMvc.perform(
                        post(BASE_URL + "/verify")

                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )

                                .content("""
                                        {
                                            "otp": "123456"
                                        }
                                        """)
                )
                .andExpect(
                        status().isUnauthorized()
                );

        verifyNoInteractions(
                phoneVerificationService
        );
    }

    @Test
    void shouldRejectMalformedOtp() throws Exception {

        mockMvc.perform(
                        post(BASE_URL + "/verify")

                                .with(authenticatedUser())

                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )

                                .content("""
                                        {
                                            "otp": "123"
                                        }
                                        """)
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(
                phoneVerificationService
        );
    }

    @Test
    void shouldRejectMissingOtp() throws Exception {

        mockMvc.perform(
                        post(BASE_URL + "/verify")

                                .with(authenticatedUser())

                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )

                                .content("{}")
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(
                phoneVerificationService
        );
    }

    @Test
    void shouldReturn400ForIncorrectOtp()
            throws Exception {

        doThrow(
                new InvalidPhoneOtpException(
                        "Phone verification OTP is invalid or expired"
                )
        ).when(phoneVerificationService)
                .verify(
                        eq(ACCOUNT_ID),
                        any(PhoneVerificationRequest.class)
                );

        mockMvc.perform(
                        post(BASE_URL + "/verify")

                                .with(authenticatedUser())

                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )

                                .content("""
                                        {
                                            "otp": "654321"
                                        }
                                        """)
                )
                .andExpect(status().isBadRequest())

                .andExpect(
                        jsonPath("$.code")
                                .value("INVALID_PHONE_OTP")
                );
    }

    // ================================================
    // STATUS TESTS
    // ================================================

    @Test
    void shouldReturnUnverifiedPhoneStatus()
            throws Exception {

        when(phoneVerificationService.getStatus(
                ACCOUNT_ID
        )).thenReturn(
                new PhoneVerificationStatusResponse(
                        PHONE_NUMBER,
                        false,
                        null
                )
        );

        mockMvc.perform(
                        get(BASE_URL + "/status")

                                .with(authenticatedUser())
                )
                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.success")
                                .value(true)
                )

                .andExpect(
                        jsonPath("$.data.phoneNumber")
                                .value(PHONE_NUMBER)
                )

                .andExpect(
                        jsonPath("$.data.phoneVerified")
                                .value(false)
                );

        verify(phoneVerificationService)
                .getStatus(ACCOUNT_ID);
    }

    @Test
    void shouldReturnVerifiedPhoneStatus()
            throws Exception {

        Instant verifiedAt =
                Instant.parse("2026-12-11T00:00:00Z");

        when(phoneVerificationService.getStatus(
                ACCOUNT_ID
        )).thenReturn(
                new PhoneVerificationStatusResponse(
                        PHONE_NUMBER,
                        true,
                        verifiedAt
                )
        );

        mockMvc.perform(
                        get(BASE_URL + "/status")

                                .with(authenticatedUser())
                )
                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.data.phoneVerified")
                                .value(true)
                )

                .andExpect(
                        jsonPath("$.data.phoneVerifiedAt")
                                .exists()
                );
    }

    @Test
    void shouldRejectStatusWithoutAuthentication()
            throws Exception {

        mockMvc.perform(
                        get(BASE_URL + "/status")
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(
                phoneVerificationService
        );
    }
}
