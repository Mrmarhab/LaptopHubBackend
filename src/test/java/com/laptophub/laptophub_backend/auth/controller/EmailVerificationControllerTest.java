package com.laptophub.laptophub_backend.auth.controller;

import com.laptophub.laptophub_backend.auth.dto.request.EmailVerificationRequest;
import com.laptophub.laptophub_backend.auth.dto.response.EmailVerificationStatusResponse;
import com.laptophub.laptophub_backend.auth.service.EmailVerificationService;
import com.laptophub.laptophub_backend.security.config.SecurityConfig;
import com.laptophub.laptophub_backend.security.ratelimit.RateLimitService;
import com.laptophub.laptophub_backend.security.audit.SecurityAuditService;
import com.laptophub.laptophub_backend.security.service.CustomUserDetailsService;
import com.laptophub.laptophub_backend.util.TokenUtils;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import java.time.Instant;
import java.util.UUID;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = EmailVerificationController.class, properties = {
    "app.security.swagger-public=false",
    "app.security.rate-limit.enabled=false",
    "spring.jackson.deserialization.fail-on-unknown-properties=true"
})
@Import(SecurityConfig.class)
class EmailVerificationControllerTest {
    private static final String BASE = "/api/v1/auth/email";
    private static final UUID ACCOUNT = UUID.randomUUID(), SESSION = UUID.randomUUID();
    @Autowired private MockMvc mockMvc;
    @MockitoBean private EmailVerificationService emailVerificationService;
    @MockitoBean private CustomUserDetailsService userDetailsService;
    @MockitoBean private PasswordEncoder passwordEncoder;
    @MockitoBean private JwtDecoder jwtDecoder;
    @MockitoBean private RateLimitService rateLimitService;

    @MockitoBean
    private SecurityAuditService securityAuditService;
    private RequestPostProcessor authenticated() {
        return jwt().jwt(j -> j.subject(ACCOUNT.toString()).claim("sid",SESSION.toString())
            .claim("role","CUSTOMER").claim("credential_version",0L).claim("token_type","access"));
    }
    @Test void requestsVerification() throws Exception {
        mockMvc.perform(post(BASE+"/request-verification").with(authenticated())).andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
        verify(emailVerificationService).requestVerification(ACCOUNT);
    }
    @Test void rejectsAnonymousRequest() throws Exception {
        mockMvc.perform(post(BASE+"/request-verification")).andExpect(status().isUnauthorized());
        verifyNoInteractions(emailVerificationService);
    }
    @Test void allowsPublicVerification() throws Exception {
        String token = TokenUtils.generateToken();
        mockMvc.perform(post(BASE+"/verify").contentType(MediaType.APPLICATION_JSON).content("{\"token\":\""+token+"\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
        verify(emailVerificationService).verify(any(EmailVerificationRequest.class));
    }
    @Test void rejectsMissingToken() throws Exception {
        mockMvc.perform(post(BASE+"/verify").contentType(MediaType.APPLICATION_JSON).content("{}")) .andExpect(status().isBadRequest());
        verifyNoInteractions(emailVerificationService);
    }
    @Test void rejectsMalformedToken() throws Exception {
        mockMvc.perform(post(BASE+"/verify").contentType(MediaType.APPLICATION_JSON).content("{\"token\":\"invalid\"}")) .andExpect(status().isBadRequest());
        verifyNoInteractions(emailVerificationService);
    }
    @Test void returnsUnverifiedStatus() throws Exception {
        when(emailVerificationService.getStatus(ACCOUNT)).thenReturn(new EmailVerificationStatusResponse("customer@example.com",false,null));
        mockMvc.perform(get(BASE+"/status").with(authenticated())).andExpect(status().isOk()).andExpect(jsonPath("$.data.emailVerified").value(false));
    }
    @Test void returnsVerifiedStatus() throws Exception {
        when(emailVerificationService.getStatus(ACCOUNT)).thenReturn(new EmailVerificationStatusResponse("customer@example.com",true,Instant.now()));
        mockMvc.perform(get(BASE+"/status").with(authenticated())).andExpect(status().isOk()).andExpect(jsonPath("$.data.emailVerified").value(true)).andExpect(jsonPath("$.data.emailVerifiedAt").exists());
    }
    @Test void rejectsAnonymousStatus() throws Exception {
        mockMvc.perform(get(BASE+"/status")).andExpect(status().isUnauthorized());
        verifyNoInteractions(emailVerificationService);
    }
}
