package com.laptophub.laptophub_backend.security.handler;

import com.laptophub.laptophub_backend.constant.ApiConstants;
import com.laptophub.laptophub_backend.enums.ErrorCode;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.slf4j.MDC;

import org.springframework.http.HttpStatus;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;

class SecurityErrorWriterTest {

    private JsonMapper objectMapper;

    private SecurityErrorWriter writer;

    private MockHttpServletRequest request;

    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {

        objectMapper =
                JsonMapper.builder().build();

        writer = new SecurityErrorWriter(
                objectMapper
        );

        request = new MockHttpServletRequest(

                "GET",

                "/api/v1/auth/phone/status"
        );

        response =
                new MockHttpServletResponse();

        MDC.clear();
    }

    @AfterEach
    void cleanUp() {

        MDC.clear();
    }

    @Test
    void shouldWriteUnauthorizedStatus()
            throws Exception {

        writer.write(

                request,

                response,

                HttpStatus.UNAUTHORIZED,

                ErrorCode.AUTHENTICATION_REQUIRED,

                "Authentication is required"
        );

        assertEquals(
                401,
                response.getStatus()
        );
    }

    @Test
    void shouldWriteJsonResponse()
            throws Exception {

        writer.write(

                request,

                response,

                HttpStatus.FORBIDDEN,

                ErrorCode.ACCESS_DENIED,

                "Access denied"
        );

        var json = objectMapper.readTree(
                response.getContentAsString()
        );

        assertFalse(
                json.get("success").asBoolean()
        );

        assertEquals(
                403,
                json.get("status").asInt()
        );

        assertEquals(
                "ACCESS_DENIED",
                json.get("code").asText()
        );

        assertEquals(
                "Access denied",
                json.get("message").asText()
        );

        assertEquals(
                "/api/v1/auth/phone/status",
                json.get("path").asText()
        );

        assertNotNull(
                json.get("timestamp")
        );
    }

    @Test
    void shouldIncludeTraceIdFromMdc()
            throws Exception {

        MDC.put(
                ApiConstants.TRACE_ID_KEY,
                "test-trace-id"
        );

        writer.write(

                request,

                response,

                HttpStatus.UNAUTHORIZED,

                ErrorCode.AUTHENTICATION_REQUIRED,

                "Authentication is required"
        );

        var json = objectMapper.readTree(
                response.getContentAsString()
        );

        assertEquals(

                "test-trace-id",

                json.get("traceId").asText()
        );
    }

    @Test
    void shouldUseResponseTraceHeaderAsFallback()
            throws Exception {

        response.setHeader(

                ApiConstants.TRACE_ID_HEADER,

                "fallback-trace-id"
        );

        writer.write(

                request,

                response,

                HttpStatus.FORBIDDEN,

                ErrorCode.ACCESS_DENIED,

                "Access denied"
        );

        var json = objectMapper.readTree(
                response.getContentAsString()
        );

        assertEquals(

                "fallback-trace-id",

                json.get("traceId").asText()
        );
    }

    @Test
    void shouldDisableResponseCaching()
            throws Exception {

        writer.write(

                request,

                response,

                HttpStatus.UNAUTHORIZED,

                ErrorCode.AUTHENTICATION_REQUIRED,

                "Authentication is required"
        );

        assertEquals(

                "no-store",

                response.getHeader(
                        "Cache-Control"
                )
        );
    }

    @Test
    void shouldUseJsonContentType()
            throws Exception {

        writer.write(

                request,

                response,

                HttpStatus.FORBIDDEN,

                ErrorCode.ACCESS_DENIED,

                "Access denied"
        );

        assertTrue(

                response.getContentType()
                        .startsWith("application/json")
        );

        assertEquals(

                "UTF-8",

                response.getCharacterEncoding()
        );
    }

    @Test
    void shouldNotModifyCommittedResponse()
            throws Exception {

        response.setStatus(200);

        response.flushBuffer();

        writer.write(

                request,

                response,

                HttpStatus.UNAUTHORIZED,

                ErrorCode.AUTHENTICATION_REQUIRED,

                "Authentication is required"
        );

        assertEquals(
                200,
                response.getStatus()
        );

        assertTrue(
                response.getContentAsString().isEmpty()
        );
    }
}