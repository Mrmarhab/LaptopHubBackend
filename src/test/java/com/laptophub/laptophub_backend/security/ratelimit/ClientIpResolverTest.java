package com.laptophub.laptophub_backend.security.ratelimit;

import org.junit.jupiter.api.Test;

import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.*;

class ClientIpResolverTest {

    @Test
    void shouldReturnRemoteAddress() {

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.setRemoteAddr(
                "192.0.2.10"
        );

        assertEquals(

                "192.0.2.10",

                ClientIpResolver.resolve(request)
        );
    }

    @Test
    void shouldIgnoreUntrustedForwardedHeader() {

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.setRemoteAddr(
                "192.0.2.10"
        );

        request.addHeader(
                "X-Forwarded-For",
                "198.51.100.20"
        );

        assertEquals(

                "192.0.2.10",

                ClientIpResolver.resolve(request)
        );
    }

    @Test
    void shouldIgnoreUntrustedRealIpHeader() {

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.setRemoteAddr(
                "192.0.2.10"
        );

        request.addHeader(
                "X-Real-IP",
                "198.51.100.20"
        );

        assertEquals(

                "192.0.2.10",

                ClientIpResolver.resolve(request)
        );
    }

    @Test
    void shouldSupportIpv6Address() {

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.setRemoteAddr(
                "2001:db8::1"
        );

        assertEquals(

                "2001:db8::1",

                ClientIpResolver.resolve(request)
        );
    }
}