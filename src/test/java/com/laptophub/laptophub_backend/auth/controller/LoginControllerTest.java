package com.laptophub.laptophub_backend.auth.controller;
import com.laptophub.laptophub_backend.security.ratelimit.RateLimitService;
import com.laptophub.laptophub_backend.security.audit.SecurityAuditService;

import org.springframework.test.context.bean.override.mockito.MockitoBean;
import com.laptophub.laptophub_backend.auth.dto.request.LoginRequest;
import com.laptophub.laptophub_backend.auth.dto.response.LoginResponse;
import com.laptophub.laptophub_backend.auth.enums.Role;
import com.laptophub.laptophub_backend.auth.service.AuthService;
import com.laptophub.laptophub_backend.auth.service.LoginService;
import com.laptophub.laptophub_backend.auth.service.LogoutService;
import com.laptophub.laptophub_backend.auth.service.RefreshRotationService;
import com.laptophub.laptophub_backend.enums.ErrorCode;
import com.laptophub.laptophub_backend.exception.UnauthorizedException;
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
class LoginControllerTest {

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
    void shouldAllowPublicLogin()
            throws Exception {

        LoginResponse response = new LoginResponse(
                "mock-access-token",
                "mock-refresh-token",
                "Bearer",
                900L,
                Instant.now().plusSeconds(604800),
                UUID.randomUUID(),
                "customer@example.com",
                Role.CUSTOMER,
                false,
                false
        );

        when(loginService.login(
                any(LoginRequest.class)
        )).thenReturn(response);

        mockMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                  "email": "customer@example.com",
                                  "password": "MyLaptopPassword@2026"
                                }
                                """)
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.success").value(true)
                )
                .andExpect(
                        jsonPath("$.data.accessToken")
                                .value("mock-access-token")
                )
                .andExpect(
                        jsonPath("$.data.refreshToken")
                                .value("mock-refresh-token")
                )
                .andExpect(
                        jsonPath("$.data.refreshTokenExpiresAt")
                                .exists()
                )
                .andExpect(
                        jsonPath("$.data.tokenType")
                                .value("Bearer")
                )
                .andExpect(
                        jsonPath("$.data.expiresIn")
                                .value(900)
                )
                .andExpect(
                        jsonPath("$.data.role")
                                .value("CUSTOMER")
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
                        header().string(
                                "Cache-Control",
                                "no-store"
                        )
                );
    }

    @Test
    void shouldReturnUnauthorizedForInvalidCredentials()
            throws Exception {

        when(loginService.login(
                any(LoginRequest.class)
        )).thenThrow(
                new UnauthorizedException(
                        ErrorCode.INVALID_CREDENTIALS,
                        "Invalid email or password"
                )
        );

        mockMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                  "email": "customer@example.com",
                                  "password": "WrongPassword123"
                                }
                                """)
                )
                .andExpect(status().isUnauthorized())
                .andExpect(
                        jsonPath("$.success").value(false)
                )
                .andExpect(
                        jsonPath("$.code")
                                .value("INVALID_CREDENTIALS")
                );
    }

    @Test
    void shouldRejectInvalidEmail()
            throws Exception {

        mockMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                  "email": "invalid-email",
                                  "password": "MyLaptopPassword@2026"
                                }
                                """)
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(loginService);
    }

    @Test
    void shouldRejectMissingPassword()
            throws Exception {

        mockMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                  "email": "customer@example.com"
                                }
                                """)
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(loginService);
    }

    @Test
    void shouldRejectClientSuppliedRole()
            throws Exception {

        mockMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                  "email": "customer@example.com",
                                  "password": "MyLaptopPassword@2026",
                                  "role": "ADMIN"
                                }
                                """)
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(loginService);
    }

    @Test
    void shouldDenyGetLoginEndpoint()
            throws Exception {

        mockMvc.perform(
                        get("/api/v1/auth/login")
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(loginService);
    }
}
