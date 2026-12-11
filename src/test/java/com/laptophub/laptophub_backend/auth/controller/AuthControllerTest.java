package com.laptophub.laptophub_backend.auth.controller;
import com.laptophub.laptophub_backend.security.ratelimit.RateLimitService;
import com.laptophub.laptophub_backend.security.audit.SecurityAuditService;

import org.springframework.test.context.bean.override.mockito.MockitoBean;
import com.laptophub.laptophub_backend.auth.dto.request.RegisterRequest;
import com.laptophub.laptophub_backend.auth.dto.response.RegisterResponse;
import com.laptophub.laptophub_backend.auth.enums.Role;
import com.laptophub.laptophub_backend.auth.service.AuthService;
import com.laptophub.laptophub_backend.auth.service.LoginService;
import com.laptophub.laptophub_backend.auth.service.LogoutService;
import com.laptophub.laptophub_backend.auth.service.RefreshRotationService;
import com.laptophub.laptophub_backend.security.config.SecurityConfig;
import com.laptophub.laptophub_backend.security.service.CustomUserDetailsService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
        controllers = AuthController.class,
        properties = {
                "app.security.swagger-public=false",
                "app.security.rate-limit.enabled=false",
                "spring.jackson.deserialization.fail-on-unknown-properties=true"
        }
)
@Import(SecurityConfig.class)
class AuthControllerTest {

    @MockitoBean
    private RateLimitService rateLimitService;

    @MockitoBean
    private SecurityAuditService securityAuditService;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private LoginService loginService;

    @MockitoBean
    private RefreshRotationService refreshRotationService;

    @MockitoBean
    private LogoutService logoutService;

    @MockitoBean
    private CustomUserDetailsService userDetailsService;

    @MockitoBean
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void shouldAllowPublicCustomerRegistration()
            throws Exception {

        RegisterResponse response =
                new RegisterResponse(
                        UUID.randomUUID(),
                        "customer@example.com",
                        "+94771234567",
                        Role.CUSTOMER,
                        false,
                        false,
                        Instant.now()
                );

        when(authService.register(
                any(RegisterRequest.class)
        )).thenReturn(response);

        mockMvc.perform(
                        post("/api/v1/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                  "email": "customer@example.com",
                                  "phoneNumber": "0771234567",
                                  "password": "MyLaptopPassword@2026",
                                  "confirmPassword": "MyLaptopPassword@2026"
                                }
                                """)
                )
                .andExpect(status().isCreated())
                .andExpect(
                        jsonPath("$.success").value(true)
                )
                .andExpect(
                        jsonPath("$.data.role")
                                .value("CUSTOMER")
                )
                .andExpect(
                        jsonPath("$.data.emailVerified")
                                .value(false)
                )
                .andExpect(
                        jsonPath("$.data.phoneVerified")
                                .value(false)
                )
                .andExpect(
                        jsonPath("$.data.password")
                                .doesNotExist()
                )
                .andExpect(
                        jsonPath("$.data.passwordHash")
                                .doesNotExist()
                )
                .andExpect(
                        jsonPath("$.data.accessToken")
                                .doesNotExist()
                )
                .andExpect(
                        jsonPath("$.data.refreshToken")
                                .doesNotExist()
                );
    }

    @Test
    void shouldRejectInvalidEmail()
            throws Exception {

        mockMvc.perform(
                        post("/api/v1/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                  "email": "invalid-email",
                                  "phoneNumber": "0771234567",
                                  "password": "MyLaptopPassword@2026",
                                  "confirmPassword": "MyLaptopPassword@2026"
                                }
                                """)
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    @Test
    void shouldRejectMissingPassword()
            throws Exception {

        mockMvc.perform(
                        post("/api/v1/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                  "email": "customer@example.com",
                                  "phoneNumber": "0771234567"
                                }
                                """)
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    @Test
    void shouldRejectClientSuppliedAdminRole()
            throws Exception {

        mockMvc.perform(
                        post("/api/v1/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                  "email": "customer@example.com",
                                  "phoneNumber": "0771234567",
                                  "password": "MyLaptopPassword@2026",
                                  "confirmPassword": "MyLaptopPassword@2026",
                                  "role": "ADMIN"
                                }
                                """)
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    @Test
    void shouldDenyGetRegistrationEndpoint()
            throws Exception {

        mockMvc.perform(
                        get("/api/v1/auth/register")
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(authService);
    }
}
