package com.laptophub.laptophub_backend.security.audit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static com.laptophub.laptophub_backend.security.audit.SecurityEventType.*;

class SecurityAuditFilterTest {
    private SecurityAuditService service;
    private SecurityAuditFilter filter;
    @BeforeEach void setUp() {
        service = mock(SecurityAuditService.class);
        filter = new SecurityAuditFilter(service, 120);
    }
    @AfterEach void cleanUp() { SecurityContextHolder.clearContext(); }
    private MockHttpServletRequest request() {
        return new MockHttpServletRequest("GET", "/api/v1/auth/phone/status");
    }
    private MockHttpServletResponse send(MockHttpServletRequest request, int status, String challenge) throws Exception {
        var response = new MockHttpServletResponse();
        filter.doFilter(request,response,(req,res) -> {
            response.setStatus(status);
            if (challenge != null) response.setHeader("WWW-Authenticate", challenge);
        });
        return response;
    }
    @Test void recordsMissingAuthentication() throws Exception {
        var request = request();
        assertEquals(401, send(request,401,"Bearer").getStatus());
        verify(service).recordHttp(AUTHENTICATION_FAILURE,null,SecurityAuditReason.AUTHENTICATION_REQUIRED,request);
    }
    @Test void recordsInvalidToken() throws Exception {
        var request = request();
        send(request,401,"Bearer error=\"invalid_token\"");
        verify(service).recordHttp(AUTHENTICATION_FAILURE,null,SecurityAuditReason.INVALID_ACCESS_TOKEN,request);
    }
    @Test void recordsMalformedBearerRequest() throws Exception {
        var request = request();
        send(request,400,"Bearer error=\"invalid_request\"");
        verify(service).recordHttp(AUTHENTICATION_FAILURE,null,SecurityAuditReason.INVALID_AUTHENTICATION_REQUEST,request);
    }
    @Test void recordsAccessDeniedForAuthenticatedAccount() throws Exception {
        var account = UUID.randomUUID();
        var jwt = Jwt.withTokenValue("fake").header("alg","RS256").subject(account.toString()).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt,List.of()));
        var request = request();
        send(request,403,null);
        verify(service).recordHttp(ACCESS_DENIED,account,SecurityAuditReason.ACCESS_DENIED,request);
    }
    @Test void recordsRateLimitWithoutChangingStatus() throws Exception {
        var request = request();
        assertEquals(429,send(request,429,null).getStatus());
        verify(service).recordHttp(RATE_LIMIT_EXCEEDED,null,SecurityAuditReason.RATE_LIMIT_EXCEEDED,request);
    }
    @Test void doesNotDuplicateServiceLoginFailureOrOrdinaryResponses() throws Exception {
        send(new MockHttpServletRequest("POST","/api/v1/auth/login"),401,null);
        send(request(),200,null);
        send(request(),400,null);
        verifyNoInteractions(service);
    }
    @Test void skipsPreflightAndNonApiPaths() throws Exception {
        send(new MockHttpServletRequest("OPTIONS","/api/v1/auth/login"),403,null);
        send(new MockHttpServletRequest("GET","/swagger-ui/index.html"),403,null);
        verifyNoInteractions(service);
    }
    @Test void capsAuditWritesDuringFloodWithoutChangingResponse() throws Exception {
        filter = new SecurityAuditFilter(service,1);
        assertEquals(429,send(request(),429,null).getStatus());
        assertEquals(429,send(request(),429,null).getStatus());
        verify(service,times(1)).recordHttp(eq(RATE_LIMIT_EXCEEDED),isNull(),
                eq(SecurityAuditReason.RATE_LIMIT_EXCEEDED),any());
    }
}
