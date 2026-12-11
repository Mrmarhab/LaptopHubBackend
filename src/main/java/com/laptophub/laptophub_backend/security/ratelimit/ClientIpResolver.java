package com.laptophub.laptophub_backend.security.ratelimit;

import jakarta.servlet.http.HttpServletRequest;

public final class ClientIpResolver {

    private ClientIpResolver() {
    }

    public static String resolve(
            HttpServletRequest request
    ) {

        String remoteAddress =
                request.getRemoteAddr();

        if (remoteAddress == null
                || remoteAddress.isBlank()) {

            return "unknown";
        }

        return remoteAddress;
    }
}