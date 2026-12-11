package com.laptophub.laptophub_backend.auth.controller;
import com.laptophub.laptophub_backend.security.ratelimit.RateLimitService;
import com.laptophub.laptophub_backend.security.audit.SecurityAuditService;

import org.springframework.test.context.bean.override.mockito.MockitoBean;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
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
class LogoutControllerTest {

    @MockitoBean
    private RateLimitService rateLimitService;

    @MockitoBean
    private SecurityAuditService securityAuditService;

    private static final UUID ACCOUNT_ID =
            UUID.randomUUID();

    private static final UUID SESSION_ID =
            UUID.randomUUID();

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
    void shouldLogoutAuthenticatedUser()
            throws Exception {

        mockMvc.perform(
                        post("/api/v1/auth/logout")
                                .with(authenticatedJwt())
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.success").value(true)
                )
                .andExpect(
                        jsonPath("$.message")
                                .value("Logout successful")
                );

        verify(logoutService).logout(
                ACCOUNT_ID,
                SESSION_ID
        );
    }

    @Test
    void shouldRejectUnauthenticatedLogout()
            throws Exception {

        mockMvc.perform(
                        post("/api/v1/auth/logout")
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(logoutService);
    }

    @Test
    void shouldLogoutFromAllDevices()
            throws Exception {

        mockMvc.perform(
                        post("/api/v1/auth/logout-all")
                                .with(authenticatedJwt())
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.success").value(true)
                )
                .andExpect(
                        jsonPath("$.message").value(
                                "Logged out from all devices successfully"
                        )
                );

        verify(logoutService).logoutAll(
                ACCOUNT_ID,
                SESSION_ID,
                0L
        );
    }

    @Test
    void shouldRejectUnauthenticatedLogoutAll()
            throws Exception {

        mockMvc.perform(
                        post("/api/v1/auth/logout-all")
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(logoutService);
    }

    @Test
    void shouldDenyGetLogout() throws Exception {

        mockMvc.perform(
                        get("/api/v1/auth/logout")
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(logoutService);
    }

    private JwtRequestPostProcessor authenticatedJwt() {

        return jwt().jwt(token -> token

                .subject(ACCOUNT_ID.toString())

                .claim(
                        "sid",
                        SESSION_ID.toString()
                )

                .claim("role", "CUSTOMER")

                .claim("credential_version", 0L)

                .claim("token_type", "access")
        );
    }
}
