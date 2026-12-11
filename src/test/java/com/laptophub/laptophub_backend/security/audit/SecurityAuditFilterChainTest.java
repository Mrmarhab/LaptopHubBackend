package com.laptophub.laptophub_backend.security.audit;

import com.laptophub.laptophub_backend.health.controller.HealthController;
import com.laptophub.laptophub_backend.health.dto.HealthResponse;
import com.laptophub.laptophub_backend.health.service.HealthService;
import com.laptophub.laptophub_backend.security.config.SecurityConfig;
import com.laptophub.laptophub_backend.security.ratelimit.RateLimitDecision;
import com.laptophub.laptophub_backend.security.ratelimit.RateLimitPolicy;
import com.laptophub.laptophub_backend.security.ratelimit.RateLimitService;
import com.laptophub.laptophub_backend.security.service.CustomUserDetailsService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = HealthController.class, properties = {
        "app.security.swagger-public=false", "app.security.rate-limit.enabled=true"})
@Import(SecurityConfig.class)
class SecurityAuditFilterChainTest {
    @Autowired private MockMvc mvc;
    @MockitoBean private HealthService healthService;
    @MockitoBean private CustomUserDetailsService userDetailsService;
    @MockitoBean private PasswordEncoder passwordEncoder;
    @MockitoBean private JwtDecoder jwtDecoder;
    @MockitoBean private RateLimitService rateLimitService;
    @MockitoBean private SecurityAuditService auditService;

    @BeforeEach void allowRequests() {
        when(rateLimitService.tryConsume(anyString(), any(RateLimitPolicy.class)))
                .thenReturn(new RateLimitDecision(true,120,119,0));
    }
    @Test void auditsMissingTokenFromActualFilterChain() throws Exception {
        mvc.perform(get("/api/v1/auth/phone/status")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
        verify(auditService).recordHttp(eq(SecurityEventType.AUTHENTICATION_FAILURE),isNull(),
                eq(SecurityAuditReason.AUTHENTICATION_REQUIRED),any(HttpServletRequest.class));
    }
    @Test void auditsBadJwtFromActualFilterChain() throws Exception {
        when(jwtDecoder.decode("invalid.jwt.token")).thenThrow(new BadJwtException("Invalid token"));
        mvc.perform(get("/api/v1/auth/phone/status").header(HttpHeaders.AUTHORIZATION,"Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_ACCESS_TOKEN"));
        verify(auditService).recordHttp(eq(SecurityEventType.AUTHENTICATION_FAILURE),isNull(),
                eq(SecurityAuditReason.INVALID_ACCESS_TOKEN),any(HttpServletRequest.class));
    }
    @Test void auditsForbiddenRequestWithAuthenticatedAccount() throws Exception {
        var id = UUID.randomUUID();
        mvc.perform(get("/api/v1/admin/products").with(jwt().jwt(token -> token.subject(id.toString()))
                        .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
        verify(auditService).recordHttp(eq(SecurityEventType.ACCESS_DENIED),eq(id),
                eq(SecurityAuditReason.ACCESS_DENIED),any(HttpServletRequest.class));
    }
    @Test void auditFilterRunsOutsideRateLimitFilter() throws Exception {
        when(rateLimitService.tryConsume(anyString(), any(RateLimitPolicy.class)))
                .thenReturn(new RateLimitDecision(false,120,0,30));
        mvc.perform(post("/api/v1/auth/login")).andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After","30"))
                .andExpect(jsonPath("$.code").value("RATE_LIMIT_EXCEEDED"));
        verify(auditService).recordHttp(eq(SecurityEventType.RATE_LIMIT_EXCEEDED),isNull(),
                eq(SecurityAuditReason.RATE_LIMIT_EXCEEDED),any(HttpServletRequest.class));
    }
    @Test void publicHealthDoesNotCreateSecurityAuditEvent() throws Exception {
        when(healthService.checkHealth()).thenReturn(new HealthResponse("laptophub","UP","Application is running",Instant.now()));
        mvc.perform(get("/api/v1/health")).andExpect(status().isOk());
        verifyNoInteractions(auditService);
    }
}
