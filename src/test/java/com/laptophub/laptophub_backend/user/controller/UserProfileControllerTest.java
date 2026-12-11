package com.laptophub.laptophub_backend.user.controller;

import com.laptophub.laptophub_backend.auth.enums.Role;
import com.laptophub.laptophub_backend.security.audit.SecurityAuditService;
import com.laptophub.laptophub_backend.security.config.SecurityConfig;
import com.laptophub.laptophub_backend.security.ratelimit.RateLimitService;
import com.laptophub.laptophub_backend.security.service.CustomUserDetailsService;
import com.laptophub.laptophub_backend.user.dto.request.UpdateProfileRequest;
import com.laptophub.laptophub_backend.user.dto.response.*;
import com.laptophub.laptophub_backend.user.service.UserProfileService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import java.util.UUID;
import java.time.Instant;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = UserProfileController.class, properties = {"app.security.swagger-public=false", "app.security.rate-limit.enabled=false", "spring.jackson.deserialization.fail-on-unknown-properties=true"})
@Import(SecurityConfig.class)
class UserProfileControllerTest {
    private static final String BASE = "/api/v1/users/me";
    private static final String VALID = "{\"firstName\":\"Alex\",\"lastName\":\"Perera\"}";
    @Autowired MockMvc mvc;
    @MockitoBean UserProfileService service;
    @MockitoBean CustomUserDetailsService userDetailsService;
    @MockitoBean PasswordEncoder passwordEncoder;
    @MockitoBean JwtDecoder jwtDecoder;
    @MockitoBean RateLimitService rateLimitService;
    @MockitoBean SecurityAuditService securityAuditService;
    private RequestPostProcessor actor(String role) { return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role)); }
    private CurrentUserResponse response(boolean complete, Role role) {
        return new CurrentUserResponse(UUID.randomUUID(), "test@example.test", null, role, false, false, complete,
                complete ? new UserProfileResponse(UUID.randomUUID(), "Alex", "Perera", Instant.now(), Instant.now(), 0L) : null);
    }
    @Test void rejectsAnonymousGet() throws Exception { mvc.perform(get(BASE)).andExpect(status().isUnauthorized()); }
    @Test void rejectsAnonymousPut() throws Exception { mvc.perform(put(BASE+"/profile").contentType(MediaType.APPLICATION_JSON).content(VALID)).andExpect(status().isUnauthorized()); }
    @Test void getsIncompleteProfile() throws Exception {
        when(service.getCurrentProfile()).thenReturn(response(false, Role.CUSTOMER));
        mvc.perform(get(BASE).with(actor("CUSTOMER"))).andExpect(status().isOk()).andExpect(jsonPath("$.data.profileComplete").value(false)).andExpect(header().string("Cache-Control", "no-store"));
    }
    @Test void updatesProfile() throws Exception {
        when(service.updateProfile(new UpdateProfileRequest("Alex","Perera"))).thenReturn(response(true, Role.CUSTOMER));
        mvc.perform(put(BASE+"/profile").with(actor("CUSTOMER")).contentType(MediaType.APPLICATION_JSON).content(VALID)).andExpect(status().isOk()).andExpect(jsonPath("$.data.profile.firstName").value("Alex"));
        verify(service).updateProfile(new UpdateProfileRequest("Alex","Perera"));
    }
    @Test void rejectsInvalidName() throws Exception {
        mvc.perform(put(BASE+"/profile").with(actor("CUSTOMER")).contentType(MediaType.APPLICATION_JSON).content("{\"firstName\":\"A\",\"lastName\":\"Perera\"}")).andExpect(status().isBadRequest()); verifyNoInteractions(service);
    }
    @Test void rejectsMissingNames() throws Exception {
        mvc.perform(put(BASE+"/profile").with(actor("CUSTOMER")).contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isBadRequest()); verifyNoInteractions(service);
    }
    @Test void rejectsRoleInjection() throws Exception {
        mvc.perform(put(BASE+"/profile").with(actor("CUSTOMER")).contentType(MediaType.APPLICATION_JSON).content("{\"firstName\":\"Alex\",\"lastName\":\"Perera\",\"role\":\"ADMIN\"}")).andExpect(status().isBadRequest()); verifyNoInteractions(service);
    }
    @Test void allowsAdminOwnProfile() throws Exception { when(service.getCurrentProfile()).thenReturn(response(false, Role.ADMIN)); mvc.perform(get(BASE).with(actor("ADMIN"))).andExpect(status().isOk()); }
    @Test void allowsDeliveryStaffOwnProfile() throws Exception { when(service.getCurrentProfile()).thenReturn(response(false, Role.DELIVERY_STAFF)); mvc.perform(get(BASE).with(actor("DELIVERY_STAFF"))).andExpect(status().isOk()); }
    @Test void deniesUnknownRole() throws Exception { mvc.perform(get(BASE).with(actor("UNKNOWN"))).andExpect(status().isForbidden()); }
    @Test void doesNotExposePassword() throws Exception { when(service.getCurrentProfile()).thenReturn(response(true, Role.CUSTOMER)); mvc.perform(get(BASE).with(actor("CUSTOMER"))).andExpect(status().isOk()).andExpect(jsonPath("$.data.passwordHash").doesNotExist()).andExpect(jsonPath("$.data.credentialVersion").doesNotExist()); }
}
