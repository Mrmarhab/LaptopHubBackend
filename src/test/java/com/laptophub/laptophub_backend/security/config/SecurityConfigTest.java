package com.laptophub.laptophub_backend.security.config;

import com.laptophub.laptophub_backend.security.ratelimit.RateLimitService;
import com.laptophub.laptophub_backend.security.audit.SecurityAuditService;

import com.laptophub.laptophub_backend.health.controller.HealthController;
import com.laptophub.laptophub_backend.health.dto.HealthResponse;
import com.laptophub.laptophub_backend.health.service.HealthService;
import com.laptophub.laptophub_backend.security.service.CustomUserDetailsService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;

import org.springframework.context.annotation.Import;

import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.test.context.bean.override.mockito.MockitoBean;

import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.Mockito.when;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = HealthController.class,
        properties = {
                "app.security.swagger-public=false",
                "app.security.rate-limit.enabled=false"
        }
)
@Import(SecurityConfig.class)
class SecurityConfigTest {

    @MockitoBean
    private RateLimitService rateLimitService;

    @MockitoBean
    private SecurityAuditService securityAuditService;

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private JwtDecoder jwtDecoder;
    @MockitoBean
    private HealthService healthService;

    @MockitoBean
    private CustomUserDetailsService userDetailsService;

    @MockitoBean
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {

        when(healthService.checkHealth())
                .thenReturn(
                        new HealthResponse(
                                "laptophub",
                                "UP",
                                "Application is running",
                                Instant.now()
                        )
                );
    }

    @Test
    void shouldAllowPublicHealthEndpoint()
            throws Exception {

        mockMvc.perform(
                get("/api/v1/health")
        ).andExpect(
                status().isOk()
        );
    }

    @Test
    void shouldRejectAnonymousProtectedRequest()
            throws Exception {

        mockMvc.perform(
                get("/api/v1/admin/users")
        ).andExpect(
                status().isUnauthorized()
        );
    }

    @Test
    void shouldRejectUnapprovedHttpMethod()
            throws Exception {

        mockMvc.perform(
                post("/api/v1/health")
        ).andExpect(
                status().isUnauthorized()
        );
    }

    @Test
    void shouldRejectSwaggerWhenDisabled()
            throws Exception {

        mockMvc.perform(
                get("/swagger-ui/index.html")
        ).andExpect(
                status().isUnauthorized()
        );
    }

    @Test
    void shouldDenyUnknownEndpointEvenForAdmin()
            throws Exception {

        mockMvc.perform(
                get("/api/v1/unknown")
                        .with(
                                user("admin@example.com")
                                        .roles("ADMIN")
                        )
        ).andExpect(
                status().isForbidden()
        );
    }
}
