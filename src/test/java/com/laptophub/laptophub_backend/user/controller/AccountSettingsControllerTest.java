package com.laptophub.laptophub_backend.user.controller;

import com.laptophub.laptophub_backend.user.service.AccountSettingsService;
import com.laptophub.laptophub_backend.security.audit.SecurityAuditService;
import com.laptophub.laptophub_backend.security.config.SecurityConfig;
import com.laptophub.laptophub_backend.security.ratelimit.RateLimitService;
import com.laptophub.laptophub_backend.security.service.CustomUserDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@WebMvcTest(controllers=AccountSettingsController.class,properties={"app.security.swagger-public=false","app.security.rate-limit.enabled=false","spring.jackson.deserialization.fail-on-unknown-properties=true"})
@Import(SecurityConfig.class)
class AccountSettingsControllerTest {
    static final String PATH="/api/v1/users/me";
    @Autowired MockMvc mvc;
    @MockitoBean AccountSettingsService service;
    @MockitoBean CustomUserDetailsService userDetailsService;
    @MockitoBean PasswordEncoder passwordEncoder;
    @MockitoBean JwtDecoder jwtDecoder;
    @MockitoBean RateLimitService rateLimitService;
    @MockitoBean SecurityAuditService securityAuditService;
    private org.springframework.test.web.servlet.ResultActions call(String path,String body) throws Exception {
        return mvc.perform(post(PATH+path).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))).contentType("application/json").content(body));
    }
    @Test void anonymousRejected() throws Exception {mvc.perform(post(PATH+"/change-password").contentType("application/json").content("{}")).andExpect(status().isUnauthorized());verifyNoInteractions(service);}
    @Test void passwordRequestAccepted() throws Exception {call("/change-password","""
        {"currentPassword":"OldPassword@2026","newPassword":"NewPassword@2026","confirmPassword":"NewPassword@2026"}
        """).andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store"));verify(service).changePassword(any());}
    @Test void missingCurrentPasswordRejected() throws Exception {call("/email/change-request","""
        {"email":"new@example.test"}
        """).andExpect(status().isBadRequest());verifyNoInteractions(service);}
    @Test void malformedOtpRejected() throws Exception {call("/phone/confirm-change","""
        {"otp":"abc","currentPassword":"OldPassword@2026"}
        """).andExpect(status().isBadRequest());verifyNoInteractions(service);}
    @Test void malformedEmailTokenRejected() throws Exception {call("/email/confirm-change","""
        {"token":"short","currentPassword":"OldPassword@2026"}
        """).andExpect(status().isBadRequest());verifyNoInteractions(service);}
    @Test void accountIdInjectionRejected() throws Exception {call("/email/change-request","""
        {"email":"new@example.test","currentPassword":"OldPassword@2026","userAccountId":"not-allowed"}
        """).andExpect(status().isBadRequest());verifyNoInteractions(service);}
}
