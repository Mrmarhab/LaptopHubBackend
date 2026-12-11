package com.laptophub.laptophub_backend.security.handler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import org.springframework.security.access.AccessDeniedException;

import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;

class RestAccessDeniedHandlerTest {

    private JsonMapper objectMapper;

    private RestAccessDeniedHandler handler;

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

        handler =
                new RestAccessDeniedHandler(
                        writer
                );

        request = new MockHttpServletRequest(

                "GET",

                "/api/v1/admin/products"
        );

        response =
                new MockHttpServletResponse();
    }

    @Test
    void shouldReturn403Forbidden()
            throws Exception {

        handler.handle(

                request,

                response,

                new AccessDeniedException(
                        "Access denied"
                )
        );

        assertEquals(
                403,
                response.getStatus()
        );
    }

    @Test
    void shouldReturnStandardErrorResponse()
            throws Exception {

        handler.handle(

                request,

                response,

                new AccessDeniedException(
                        "Access denied"
                )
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

                "/api/v1/admin/products",

                json.get("path").asText()
        );
    }

    @Test
    void shouldNotExposeInternalAccessRules()
            throws Exception {

        handler.handle(

                request,

                response,

                new AccessDeniedException(
                        "Internal administrator permission details"
                )
        );

        assertFalse(

                response.getContentAsString()
                        .contains(
                                "Internal administrator permission details"
                        )
        );
    }

    @Test
    void shouldDisableResponseCaching()
            throws Exception {

        handler.handle(

                request,

                response,

                new AccessDeniedException(
                        "Access denied"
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

        handler.handle(

                request,

                response,

                new AccessDeniedException(
                        "Access denied"
                )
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