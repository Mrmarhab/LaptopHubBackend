package com.laptophub.laptophub_backend.security.config;

import com.laptophub.laptophub_backend.health.controller.HealthController;
import com.laptophub.laptophub_backend.health.dto.HealthResponse;
import com.laptophub.laptophub_backend.health.service.HealthService;
import com.laptophub.laptophub_backend.security.audit.SecurityAuditService;
import com.laptophub.laptophub_backend.security.ratelimit.RateLimitService;
import com.laptophub.laptophub_backend.security.service.CustomUserDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.time.Instant;
import java.util.UUID;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = HealthController.class, properties = {
        "app.security.swagger-public=false", "app.security.rate-limit.enabled=false"})
@Import(SecurityConfig.class)
class SecurityErrorResponseTest {
    @Autowired private MockMvc mockMvc;
    @MockitoBean private HealthService healthService;
    @MockitoBean private CustomUserDetailsService userDetailsService;
    @MockitoBean private PasswordEncoder passwordEncoder;
    @MockitoBean private JwtDecoder jwtDecoder;
    @MockitoBean private RateLimitService rateLimitService;
    @MockitoBean private SecurityAuditService securityAuditService;

    @Test void shouldReturnJson401ForMissingToken() throws Exception {
        mockMvc.perform(get("/api/v1/auth/phone/status"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"))
                .andExpect(jsonPath("$.message").value("Authentication is required"))
                .andExpect(jsonPath("$.path").value("/api/v1/auth/phone/status"))
                .andExpect(jsonPath("$.timestamp").exists());
    }
    @Test void shouldIncludeBearerChallenge() throws Exception {
        mockMvc.perform(get("/api/v1/auth/email/status"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE,"Bearer"));
    }
    @Test void shouldReturnJson401ForInvalidJwt() throws Exception {
        when(jwtDecoder.decode("invalid.jwt.token")).thenThrow(new BadJwtException("Internal JWT validation error"));
        mockMvc.perform(get("/api/v1/auth/phone/status").header(HttpHeaders.AUTHORIZATION,"Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_ACCESS_TOKEN"))
                .andExpect(jsonPath("$.message").value("Access token is invalid or expired"))
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE,"Bearer error=\"invalid_token\""));
    }
    @Test void shouldReturnJson403ForUnapprovedEndpoint() throws Exception {
        mockMvc.perform(get("/api/v1/admin/products").with(jwt()
                        .jwt(token -> token.subject(UUID.randomUUID().toString()).claim("role","CUSTOMER"))
                        .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"))
                .andExpect(jsonPath("$.path").value("/api/v1/admin/products"));
    }
    @Test void shouldDenyUnapprovedEndpointEvenForAdmin() throws Exception {
        mockMvc.perform(get("/api/v1/unknown").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
    }
    @Test void shouldDisableCachingFor401Response() throws Exception {
        mockMvc.perform(get("/api/v1/auth/phone/status")).andExpect(status().isUnauthorized())
                .andExpect(header().string("Cache-Control","no-store"));
    }
    @Test void shouldDisableCachingFor403Response() throws Exception {
        mockMvc.perform(get("/api/v1/unknown").with(jwt())).andExpect(status().isForbidden())
                .andExpect(header().string("Cache-Control","no-store"));
    }
    @Test void shouldStillAllowPublicHealthEndpoint() throws Exception {
        when(healthService.checkHealth()).thenReturn(new HealthResponse("laptophub","UP","Application is running",Instant.now()));
        mockMvc.perform(get("/api/v1/health")).andExpect(status().isOk());
    }
}
