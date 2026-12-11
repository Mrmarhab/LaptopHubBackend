package com.laptophub.laptophub_backend.security.handler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import org.springframework.security.authentication.InsufficientAuthenticationException;

import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;

import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;

import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;

class RestAuthenticationEntryPointTest {

    private JsonMapper objectMapper;

    private RestAuthenticationEntryPoint entryPoint;

    private MockHttpServletRequest request;

    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {

        objectMapper =
                JsonMapper.builder().build();

        SecurityErrorWriter writer =
                new SecurityErrorWriter(
                        objectMapper
                );

        entryPoint =
                new RestAuthenticationEntryPoint(
                        writer
                );

        request = new MockHttpServletRequest(

                "GET",

                "/api/v1/auth/phone/status"
        );

        response =
                new MockHttpServletResponse();
    }

    @Test
    void shouldReturn401ForMissingAuthentication()
            throws Exception {

        entryPoint.commence(

                request,

                response,

                new InsufficientAuthenticationException(
                        "Authentication missing"
                )
        );

        assertEquals(
                401,
                response.getStatus()
        );

        var json = objectMapper.readTree(
                response.getContentAsString()
        );

        assertEquals(

                "AUTHENTICATION_REQUIRED",

                json.get("code").asText()
        );
    }

    @Test
    void shouldReturnBearerChallengeForMissingToken()
            throws Exception {

        entryPoint.commence(

                request,

                response,

                new InsufficientAuthenticationException(
                        "Authentication missing"
                )
        );

        assertEquals(

                "Bearer",

                response.getHeader(
                        "WWW-Authenticate"
                )
        );
    }

    @Test
    void shouldReturn401ForInvalidAccessToken()
            throws Exception {

        entryPoint.commence(

                request,

                response,

                new InvalidBearerTokenException(
                        "JWT signature is invalid"
                )
        );

        assertEquals(
                401,
                response.getStatus()
        );

        var json = objectMapper.readTree(
                response.getContentAsString()
        );

        assertEquals(

                "INVALID_ACCESS_TOKEN",

                json.get("code").asText()
        );
    }

    @Test
    void shouldReturnInvalidTokenChallenge()
            throws Exception {

        entryPoint.commence(

                request,

                response,

                new InvalidBearerTokenException(
                        "Expired access token"
                )
        );

        assertEquals(

                "Bearer error=\"invalid_token\"",

                response.getHeader(
                        "WWW-Authenticate"
                )
        );
    }

    @Test
    void shouldNotExposeInternalExceptionMessage()
            throws Exception {

        entryPoint.commence(

                request,

                response,

                new InvalidBearerTokenException(
                        "Internal JWT signature validation details"
                )
        );

        assertFalse(

                response.getContentAsString()
                        .contains(
                                "Internal JWT signature validation details"
                        )
        );

        var json = objectMapper.readTree(
                response.getContentAsString()
        );

        assertEquals(

                "Access token is invalid or expired",

                json.get("message").asText()
        );
    }

    @Test
    void shouldReturn400ForInvalidAuthenticationRequest()
            throws Exception {

        OAuth2AuthenticationException exception =
                new OAuth2AuthenticationException(

                        new OAuth2Error(
                                "invalid_request"
                        )
                );

        entryPoint.commence(

                request,

                response,

                exception
        );

        assertEquals(
                400,
                response.getStatus()
        );

        assertEquals(

                "Bearer error=\"invalid_request\"",

                response.getHeader(
                        "WWW-Authenticate"
                )
        );

        var json = objectMapper.readTree(
                response.getContentAsString()
        );

        assertEquals(

                "INVALID_AUTHENTICATION_REQUEST",

                json.get("code").asText()
        );
    }

    @Test
    void shouldNotCacheAuthenticationError()
            throws Exception {

        entryPoint.commence(

                request,

                response,

                new InsufficientAuthenticationException(
                        "Authentication missing"
                )
        );

        assertEquals(

                "no-store",

                response.getHeader(
                        "Cache-Control"
                )
        );
    }

    @Test
    void shouldNotModifyCommittedResponse()
            throws Exception {

        response.setStatus(200);

        response.flushBuffer();

        entryPoint.commence(

                request,

                response,

                new InsufficientAuthenticationException(
                        "Authentication missing"
                )
        );

        assertEquals(
                200,
                response.getStatus()
        );

        assertNull(
                response.getHeader(
                        "WWW-Authenticate"
                )
        );
    }
}