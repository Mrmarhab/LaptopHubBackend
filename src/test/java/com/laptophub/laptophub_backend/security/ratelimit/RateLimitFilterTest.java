package com.laptophub.laptophub_backend.security.ratelimit;

import jakarta.servlet.FilterChain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.mock.env.MockEnvironment;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RateLimitFilterTest {

    private RateLimitFilter filter;

    private FilterChain filterChain;

    private MockEnvironment environment;

    @BeforeEach
    void setUp() {

        environment = new MockEnvironment()

                .withProperty(
                        "app.security.rate-limit.enabled",
                        "true"
                )

                .withProperty(
                        "app.security.rate-limit.login-per-minute",
                        "2"
                );

        RateLimitService service =
                new RateLimitService(
                        10000,
                        Clock.systemUTC()
                );

        filter = new RateLimitFilter(

                service,

                JsonMapper.builder().build(),

                environment
        );

        filterChain = mock(FilterChain.class);
    }

    private MockHttpServletRequest loginRequest(
            String ip
    ) {

        MockHttpServletRequest request =
                new MockHttpServletRequest(

                        "POST",

                        "/api/v1/auth/login"
                );

        request.setRemoteAddr(ip);

        return request;
    }

    @Test
    void shouldAllowRequestWithinLimit()
            throws Exception {

        MockHttpServletRequest request =
                loginRequest("192.0.2.10");

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        filter.doFilter(
                request,
                response,
                filterChain
        );

        verify(filterChain)
                .doFilter(request, response);
    }

    @Test
    void shouldRejectThirdLoginRequest()
            throws Exception {

        for (int i = 0; i < 2; i++) {

            filter.doFilter(

                    loginRequest("192.0.2.10"),

                    new MockHttpServletResponse(),

                    filterChain
            );
        }

        MockHttpServletRequest request =
                loginRequest("192.0.2.10");

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        filter.doFilter(

                request,

                response,

                filterChain
        );

        assertEquals(
                429,
                response.getStatus()
        );

        assertNotNull(
                response.getHeader("Retry-After")
        );

        assertTrue(

                response.getContentAsString()
                        .contains("RATE_LIMIT_EXCEEDED")
        );

        verify(filterChain, times(2))
                .doFilter(any(), any());
    }

    @Test
    void shouldMaintainSeparateIpCounters()
            throws Exception {

        for (int i = 0; i < 2; i++) {

            filter.doFilter(

                    loginRequest("192.0.2.10"),

                    new MockHttpServletResponse(),

                    filterChain
            );
        }

        MockHttpServletRequest request =
                loginRequest("192.0.2.20");

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        filter.doFilter(
                request,
                response,
                filterChain
        );

        verify(filterChain)
                .doFilter(request, response);
    }

    @Test
    void shouldSkipHealthEndpoint()
            throws Exception {

        MockHttpServletRequest request =
                new MockHttpServletRequest(

                        "GET",

                        "/api/v1/health"
                );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        filter.doFilter(

                request,

                response,

                filterChain
        );

        verify(filterChain)
                .doFilter(request, response);
    }

    @Test
    void shouldSkipCorsPreflightRequest()
            throws Exception {

        MockHttpServletRequest request =
                new MockHttpServletRequest(

                        "OPTIONS",

                        "/api/v1/auth/login"
                );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        filter.doFilter(

                request,

                response,

                filterChain
        );

        verify(filterChain)
                .doFilter(request, response);
    }

    @Test
    void shouldAllowRequestsWhenDisabled()
            throws Exception {

        environment.setProperty(

                "app.security.rate-limit.enabled",

                "false"
        );

        for (int i = 0; i < 5; i++) {

            filter.doFilter(

                    loginRequest("192.0.2.10"),

                    new MockHttpServletResponse(),

                    filterChain
            );
        }

        verify(filterChain, times(5))
                .doFilter(any(), any());
    }
}