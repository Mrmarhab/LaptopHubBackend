package com.laptophub.laptophub_backend.auth.controller;
import com.laptophub.laptophub_backend.security.ratelimit.RateLimitService;
import com.laptophub.laptophub_backend.security.audit.SecurityAuditService;

import org.springframework.test.context.bean.override.mockito.MockitoBean;
import com.laptophub.laptophub_backend.auth.dto.request.RefreshTokenRequest;
import com.laptophub.laptophub_backend.auth.dto.response.RefreshTokenResponse;
import com.laptophub.laptophub_backend.auth.service.AuthService;
import com.laptophub.laptophub_backend.auth.service.LoginService;
import com.laptophub.laptophub_backend.auth.service.LogoutService;
import com.laptophub.laptophub_backend.auth.service.RefreshRotationService;
import com.laptophub.laptophub_backend.enums.ErrorCode;
import com.laptophub.laptophub_backend.exception.UnauthorizedException;
import com.laptophub.laptophub_backend.security.config.SecurityConfig;
import com.laptophub.laptophub_backend.security.service.CustomUserDetailsService;
import com.laptophub.laptophub_backend.util.TokenUtils;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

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
class RefreshControllerTest {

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
    void shouldAllowPublicRefresh()
            throws Exception {

        String oldToken =
                TokenUtils.generateToken();

        String newToken =
                TokenUtils.generateToken();

        RefreshTokenResponse response =
                new RefreshTokenResponse(
                        "mock-access-token",
                        newToken,
                        "Bearer",
                        900L,
                        Instant.now().plusSeconds(604800)
                );

        when(refreshRotationService.refresh(
                any(RefreshTokenRequest.class)
        )).thenReturn(response);

        mockMvc.perform(
                        post("/api/v1/auth/refresh")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                  "refreshToken": "%s"
                                }
                                """.formatted(oldToken))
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
                                .value(newToken)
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
                        jsonPath("$.data.refreshTokenExpiresAt")
                                .exists()
                )
                .andExpect(
                        header().string(
                                "Cache-Control",
                                "no-store"
                        )
                );
    }

    @Test
    void shouldRejectInvalidRefreshToken()
            throws Exception {

        String token = TokenUtils.generateToken();

        when(refreshRotationService.refresh(
                any(RefreshTokenRequest.class)
        )).thenThrow(
                new UnauthorizedException(
                        ErrorCode.INVALID_REFRESH_TOKEN,
                        "Refresh token is invalid or expired"
                )
        );

        mockMvc.perform(
                        post("/api/v1/auth/refresh")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                  "refreshToken": "%s"
                                }
                                """.formatted(token))
                )
                .andExpect(status().isUnauthorized())
                .andExpect(
                        jsonPath("$.success").value(false)
                )
                .andExpect(
                        jsonPath("$.code")
                                .value("INVALID_REFRESH_TOKEN")
                );
    }

    @Test
    void shouldRejectMissingRefreshToken()
            throws Exception {

        mockMvc.perform(
                        post("/api/v1/auth/refresh")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(refreshRotationService);
    }

    @Test
    void shouldRejectMalformedRefreshToken()
            throws Exception {

        mockMvc.perform(
                        post("/api/v1/auth/refresh")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                  "refreshToken": "invalid"
                                }
                                """)
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(refreshRotationService);
    }

    @Test
    void shouldDenyGetRefreshEndpoint()
            throws Exception {

        mockMvc.perform(
                        get("/api/v1/auth/refresh")
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(refreshRotationService);
    }
}
