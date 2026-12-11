package com.laptophub.laptophub_backend.user.controller;

import com.laptophub.laptophub_backend.auth.enums.Role;
import com.laptophub.laptophub_backend.pagination.PageResponse;
import com.laptophub.laptophub_backend.user.dto.response.AdminUserResponse;
import com.laptophub.laptophub_backend.user.service.AdminUserService;
import com.laptophub.laptophub_backend.security.audit.SecurityAuditService;
import com.laptophub.laptophub_backend.security.config.SecurityConfig;
import com.laptophub.laptophub_backend.security.ratelimit.RateLimitService;
import com.laptophub.laptophub_backend.security.service.CustomUserDetailsService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;

import static org.springframework.security.test.web.servlet.request
        .SecurityMockMvcRequestPostProcessors.jwt;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.*;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.*;

@WebMvcTest(
        controllers = AdminUserController.class,
        properties = {
                "app.security.swagger-public=false",
                "app.security.rate-limit.enabled=false",
                "spring.jackson.deserialization.fail-on-unknown-properties=true"
        }
)
@Import(SecurityConfig.class)
class AdminUserControllerTest {

    private static final String PATH =
            "/api/v1/admin/users";

    private static final String VALID = """
            {
                "email": "staff@example.test",
                "phoneNumber": "0771234567",
                "firstName": "Alex",
                "lastName": "Perera",
                "password": "StrongPassword@2026",
                "confirmPassword": "StrongPassword@2026"
            }
            """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AdminUserService service;

    @MockitoBean
    private CustomUserDetailsService userDetailsService;

    @MockitoBean
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private RateLimitService rateLimitService;

    @MockitoBean
    private SecurityAuditService securityAuditService;

    private final UUID id = UUID.randomUUID();

    // ======================================================
    // HELPER — AUTHENTICATED USER
    // ======================================================

    private RequestPostProcessor actor(String role) {

        return jwt()
                .authorities(
                        new SimpleGrantedAuthority(
                                "ROLE_" + role
                        )
                );
    }

    // ======================================================
    // HELPER — SAMPLE RESPONSE
    // ======================================================

    private AdminUserResponse response() {

        return new AdminUserResponse(
                id,
                "staff@example.test",
                "+94771234567",
                Role.DELIVERY_STAFF,
                true,
                false,
                false,
                "Alex",
                "Perera",
                true,
                Instant.now(),
                Instant.now(),
                null
        );
    }

    // ======================================================
    // TEST 01 — ANONYMOUS ACCESS DENIED
    // ======================================================

    @Test
    void anonymousDenied() throws Exception {

        mvc.perform(
                        get(PATH)
                )
                .andExpect(
                        status().isUnauthorized()
                );

        verifyNoInteractions(service);
    }

    // ======================================================
    // TEST 02 — CUSTOMER ACCESS DENIED
    // ======================================================

    @Test
    void customerDenied() throws Exception {

        mvc.perform(
                        get(PATH)
                                .with(actor("CUSTOMER"))
                )
                .andExpect(
                        status().isForbidden()
                );

        verifyNoInteractions(service);
    }

    // ======================================================
    // TEST 03 — DELIVERY STAFF ACCESS DENIED
    // ======================================================

    @Test
    void deliveryStaffDenied() throws Exception {

        mvc.perform(
                        patch(PATH + "/" + id + "/disable")
                                .with(actor("DELIVERY_STAFF"))
                )
                .andExpect(
                        status().isForbidden()
                );

        verifyNoInteractions(service);
    }

    // ======================================================
    // TEST 04 — LIST MANAGED USERS
    // ======================================================

    @Test
    void list() throws Exception {

        when(
                service.list(
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null
                )
        ).thenReturn(
                PageResponse.from(
                        new PageImpl<>(
                                List.of(response())
                        )
                )
        );

        mvc.perform(
                        get(PATH)
                                .with(actor("ADMIN"))
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        jsonPath("$.data.content[0].role")
                                .value("DELIVERY_STAFF")
                )
                .andExpect(
                        header().string(
                                "Cache-Control",
                                "no-store"
                        )
                );

        verify(service).list(
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );
    }

    // ======================================================
    // TEST 05 — GET INDIVIDUAL USER
    // ======================================================

    @Test
    void details() throws Exception {

        when(service.get(id))
                .thenReturn(response());

        mvc.perform(
                        get(PATH + "/" + id)
                                .with(actor("ADMIN"))
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        jsonPath("$.data.id")
                                .value(id.toString())
                )
                .andExpect(
                        jsonPath("$.data.passwordHash")
                                .doesNotExist()
                )
                .andExpect(
                        jsonPath("$.data.password")
                                .doesNotExist()
                );

        verify(service).get(id);
    }

    // ======================================================
    // TEST 06 — CREATE DELIVERY STAFF
    // ======================================================

    @Test
    void create() throws Exception {

        when(
                service.createDeliveryStaff(any())
        ).thenReturn(response());

        mvc.perform(
                        post(PATH + "/delivery-staff")
                                .with(actor("ADMIN"))
                                .contentType("application/json")
                                .content(VALID)
                )
                .andExpect(
                        status().isCreated()
                )
                .andExpect(
                        header().string(
                                "Location",
                                PATH + "/" + id
                        )
                )
                .andExpect(
                        jsonPath("$.data.role")
                                .value("DELIVERY_STAFF")
                )
                .andExpect(
                        jsonPath("$.data.password")
                                .doesNotExist()
                )
                .andExpect(
                        jsonPath("$.data.passwordHash")
                                .doesNotExist()
                );

        verify(service).createDeliveryStaff(any());
    }

    // ======================================================
    // TEST 07 — ENABLE ACCOUNT
    // ======================================================

    @Test
    void enable() throws Exception {

        when(service.enable(id))
                .thenReturn(response());

        mvc.perform(
                        patch(PATH + "/" + id + "/enable")
                                .with(actor("ADMIN"))
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        jsonPath("$.data.enabled")
                                .value(true)
                );

        verify(service).enable(id);
    }

    // ======================================================
    // TEST 08 — DISABLE ACCOUNT
    // ======================================================

    @Test
    void disable() throws Exception {

        AdminUserResponse disabledResponse =
                new AdminUserResponse(
                        id,
                        "staff@example.test",
                        "+94771234567",
                        Role.DELIVERY_STAFF,
                        false,
                        false,
                        false,
                        "Alex",
                        "Perera",
                        true,
                        Instant.now(),
                        Instant.now(),
                        null
                );

        when(service.disable(id))
                .thenReturn(disabledResponse);

        mvc.perform(
                        patch(PATH + "/" + id + "/disable")
                                .with(actor("ADMIN"))
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        jsonPath("$.data.enabled")
                                .value(false)
                );

        verify(service).disable(id);
    }

    // ======================================================
    // TEST 09 — REJECT ROLE INJECTION
    // ======================================================

    @Test
    void rejectRoleInjection() throws Exception {

        String invalidRequest = """
                {
                    "email": "staff@example.test",
                    "phoneNumber": "0771234567",
                    "firstName": "Alex",
                    "lastName": "Perera",
                    "password": "StrongPassword@2026",
                    "confirmPassword": "StrongPassword@2026",
                    "role": "ADMIN"
                }
                """;

        mvc.perform(
                        post(PATH + "/delivery-staff")
                                .with(actor("ADMIN"))
                                .contentType("application/json")
                                .content(invalidRequest)
                )
                .andExpect(
                        status().isBadRequest()
                );

        verifyNoInteractions(service);
    }

    // ======================================================
    // TEST 10 — REJECT INVALID EMAIL
    // ======================================================

    @Test
    void rejectInvalidEmail() throws Exception {

        String invalidRequest = VALID.replace(
                "staff@example.test",
                "not-an-email"
        );

        mvc.perform(
                        post(PATH + "/delivery-staff")
                                .with(actor("ADMIN"))
                                .contentType("application/json")
                                .content(invalidRequest)
                )
                .andExpect(
                        status().isBadRequest()
                );

        verifyNoInteractions(service);
    }
}